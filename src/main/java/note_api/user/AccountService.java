package note_api.user;

import note_api.auth.AuthServerClient;
import note_api.auth.dto.UserResponse;
import note_api.common.PasswordRules;
import note_api.common.constants.DelYn;
import note_api.common.exception.ApiException;
import note_api.common.exception.AuthServerException;
import note_api.common.exception.ErrorCode;
import note_api.file.FileService;
import note_api.file.FileStore;
import note_api.file.StoredFile;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 로그인 계정의 조회·비밀번호 변경·프로필 사진·서명. 계정 정보는 Auth, 사진은 공통 파일 저장. */
@Service
public class AccountService {

    private static final Pattern DATA_URL = Pattern.compile(
            "^data:image/(jpeg|png|webp);base64,([A-Za-z0-9+/=]+)$");
    private static final int MAX_CHARS = 300_000;
    private static final int MAX_BYTES = 200_000;

    private static final int MAX_SIGNATURES = 10;
    private static final int MAX_SIGNATURE_NAME = 40;
    private static final int MAX_SIGNATURE_BODY = 200_000;

    private final AuthServerClient authServerClient;
    private final SysUserProfileRepository sysUserProfileRepository;
    private final SysMailSignatureRepository sysMailSignatureRepository;
    private final FileStore fileStore;
    private final FileService fileService;

    /** 계정의 프로필 파일 그룹. fileGroupSeq 가 없으면 아직 연결 전. */
    private record ProfileLink(long userSeq, Long fileGroupSeq) {
    }

    /** Auth 호출과 공통 파일 저장 주입. */
    public AccountService(
            AuthServerClient authServerClient,
            SysUserProfileRepository sysUserProfileRepository,
            SysMailSignatureRepository sysMailSignatureRepository,
            FileStore fileStore,
            FileService fileService) {
        this.authServerClient = authServerClient;
        this.sysUserProfileRepository = sysUserProfileRepository;
        this.sysMailSignatureRepository = sysMailSignatureRepository;
        this.fileStore = fileStore;
        this.fileService = fileService;
    }

    /** JWT sub로 아이디·메일 주소·로그인 방식 조회. */
    public AccountResponse getAccount(Jwt jwt) {

        UserResponse user = call(() -> authServerClient.getUser(userId(jwt)));

        return new AccountResponse(user.userId(), user.mailAddress(), user.authProvider());
    }

    /** 계정 서명 목록. 사용 중인 서명만 active. */
    @Transactional(readOnly = true)
    public List<SignatureResponse> getSignatures(Jwt jwt) {

        return listSignatures(requireAccount(userId(jwt)));
    }

    /** 서명 목록 저장. */
    @Transactional
    public void saveSignatures(Jwt jwt, List<SignatureSaveRequest> signatures) {

        replaceSignatures(requireAccount(userId(jwt)), signatures == null ? List.of() : signatures);
    }

    /** 현재 비밀번호 확인. 저장 확인 전에 호출. */
    public void checkPassword(Jwt jwt, PasswordCheckRequest request) {

        String currentPassword = request == null || request.currentPassword() == null
                ? ""
                : request.currentPassword();

        if (!StringUtils.hasText(currentPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호를 입력해 주세요.");
        }

        String userId = userId(jwt);
        call(() -> {
            authServerClient.checkPassword(userId, currentPassword);

            return Boolean.TRUE;
        });
    }

    /** 프로필 사진 저장. image가 있으면 저장, removeImage면 삭제. */
    @Transactional
    public void saveProfile(Jwt jwt, ProfileImageSaveRequest request) {

        ProfileImageSaveRequest body = request == null
                ? new ProfileImageSaveRequest(null, null, false)
                : request;
        String userId = userId(jwt);
        String image = body.image() == null ? "" : body.image().trim();

        if (StringUtils.hasText(image)) {
            saveProfileImage(userId, image, body.originName());
            return;
        }

        if (!body.removeImage()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "저장할 사진이 없습니다.");
        }

        String removedPath = clearProfileImage(userId);

        if (StringUtils.hasText(removedPath)) {
            fileStore.delete(removedPath);
        }
    }

    /** 현재 비밀번호 확인 후 계정·메일함 비밀번호 변경. */
    public void savePassword(Jwt jwt, AccountPasswordSaveRequest request) {

        AccountPasswordSaveRequest body = request == null
                ? new AccountPasswordSaveRequest(null, null)
                : request;
        String currentPassword = body.currentPassword() == null ? "" : body.currentPassword();
        String newPassword = body.newPassword() == null ? "" : body.newPassword();

        if (!StringUtils.hasText(currentPassword) || !StringUtils.hasText(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호를 입력해 주세요.");
        }

        // 8자 이상, 영문·숫자·특수문자.
        if (!PasswordRules.matches(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, PasswordRules.MESSAGE);
        }

        String userId = userId(jwt);
        call(() -> {
            authServerClient.changePassword(userId, currentPassword, newPassword);

            return Boolean.TRUE;
        });
    }

    /** 계정의 서명 목록. 사용 중인 서명만 active. */
    private List<SignatureResponse> listSignatures(SysUserProfile account) {

        List<SignatureResponse> signatures = new ArrayList<>();

        for (SysMailSignature row : sysMailSignatureRepository
                .findByUserSeqAndDelYnOrderBySignatureSeqAsc(account.getUserSeq(), DelYn.N)) {
            signatures.add(new SignatureResponse(
                    row.getSignatureSeq(),
                    row.getSignatureName(),
                    row.getSignatureBody(),
                    row.isActive()));
        }

        return signatures;
    }

    /** 서명 목록 저장. 빠진 서명은 삭제하고, active 하나면 그 행을 사용으로 표시. */
    private void replaceSignatures(SysUserProfile user, List<SignatureSaveRequest> signatures) {

        if (signatures.size() > MAX_SIGNATURES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명은 10개까지 추가할 수 있습니다.");
        }

        long activeCount = signatures.stream().filter(SignatureSaveRequest::active).count();

        if (activeCount > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사용할 서명은 하나만 고를 수 있습니다.");
        }

        List<SysMailSignature> stored = sysMailSignatureRepository
                .findByUserSeqAndDelYnOrderBySignatureSeqAsc(user.getUserSeq(), DelYn.N);
        Map<Long, SysMailSignature> bySeq = new LinkedHashMap<>();

        for (SysMailSignature row : stored) {
            bySeq.put(row.getSignatureSeq(), row);
        }

        Set<Long> kept = new HashSet<>();

        // 유일 인덱스 때문에 사용 표시를 먼저 모두 해제.
        for (SysMailSignature row : stored) {
            row.assignActive(false, user.getUserSeq());
        }

        sysMailSignatureRepository.flush();

        for (SignatureSaveRequest item : signatures) {
            String name = item.name() == null ? "" : item.name().trim();
            String body = item.body() == null ? "" : item.body().trim();

            if (!StringUtils.hasText(name)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명 이름을 입력해 주세요.");
            }

            if (name.length() > MAX_SIGNATURE_NAME) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명 이름은 40자까지 입력할 수 있습니다.");
            }

            if (!StringUtils.hasText(body)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명을 입력해 주세요.");
            }

            if (body.length() > MAX_SIGNATURE_BODY) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명이 너무 깁니다.");
            }

            SysMailSignature row;

            if (item.signatureSeq() == null) {
                row = sysMailSignatureRepository.save(
                        SysMailSignature.create(user.getUserSeq(), name, body, user.getUserSeq()));

            } else {
                row = bySeq.get(item.signatureSeq());

                if (row == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "서명을 찾지 못했습니다.");
                }

                row.update(name, body, user.getUserSeq());
                kept.add(row.getSignatureSeq());
            }

            row.assignActive(item.active(), user.getUserSeq());
        }

        for (SysMailSignature row : stored) {
            if (!kept.contains(row.getSignatureSeq())) {
                row.softDelete(user.getUserSeq());
            }
        }
    }

    /** 프로필 사진 data URL. 없으면 빈 문자열. */
    @Transactional(readOnly = true)
    public String getProfileImage(Jwt jwt) {

        String userId = userId(jwt);

        if (!allowedUserId(userId)) {
            return "";
        }

        ProfileLink group = requireUser(userId);

        if (group.fileGroupSeq() == null) {
            return "";
        }

        Optional<StoredFile> file = fileService.findActive(group.fileGroupSeq());

        if (file.isEmpty() || !StringUtils.hasText(file.get().filePath())) {
            return "";
        }

        byte[] bytes = fileStore.read(file.get().filePath());

        if (bytes == null) {
            return "";
        }

        String type = StringUtils.hasText(file.get().contentType()) ? file.get().contentType() : "image/jpeg";

        return "data:" + type + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }

    /** jpeg/png/webp data URL 저장. */
    private void saveProfileImage(String userId, String image, String originName) {

        Matcher matcher = DATA_URL.matcher(image);

        if (!matcher.matches() || image.length() > MAX_CHARS || !allowedUserId(userId)) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }

        byte[] bytes = decode(matcher.group(2));

        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }

        String ext = "jpeg".equals(matcher.group(1)) ? "jpg" : matcher.group(1);
        String contentType = "image/" + matcher.group(1);
        String relativePath = "profile-image/" + userId + "." + ext;
        ProfileLink group = ensure(userId);
        fileStore.write(relativePath, bytes);
        String previousPath = fileService.replaceActive(
                group.fileGroupSeq(), relativePath, originName, contentType, bytes.length, group.userSeq());

        // 이전 경로가 있으면 이전 파일 삭제. 같은 경로면 빈 값.
        if (StringUtils.hasText(previousPath)) {
            fileStore.delete(previousPath);
        }
    }

    /** 프로필 사진 파일과 파일 행 삭제. 그룹 순번은 유지. */
    @Transactional
    public void deleteProfileImage(String userId) {

        String path = clearProfileImage(userId);

        if (StringUtils.hasText(path)) {
            fileStore.delete(path);
        }
    }

    /** 프로필 파일 행 삭제. 지울 바이트 경로를 반환. 그룹 순번은 유지. */
    private String clearProfileImage(String userId) {

        if (!allowedUserId(userId)) {
            return "";
        }

        ProfileLink group = requireUser(userId);

        if (group.fileGroupSeq() == null) {
            return "";
        }

        String path = fileService.findActive(group.fileGroupSeq())
                .map(StoredFile::filePath)
                .filter(StringUtils::hasText)
                .orElse("");

        fileService.deleteActive(group.fileGroupSeq(), group.userSeq());

        return path;
    }

    /** 프로필 파일 그룹이 없으면 생성 후 계정에 저장. */
    private ProfileLink ensure(String userId) {

        SysUserProfile user = requireAccount(userId);

        if (user.getProfileFileGroupSeq() != null) {
            return new ProfileLink(user.getUserSeq(), user.getProfileFileGroupSeq());
        }

        long fileGroupSeq = fileService.createGroup(user.getUserSeq());
        user.assignProfileFileGroup(fileGroupSeq);

        return new ProfileLink(user.getUserSeq(), fileGroupSeq);
    }

    /** 프로필 파일 그룹 조회. 계정이 없으면 예외. */
    private ProfileLink requireUser(String userId) {

        SysUserProfile user = requireAccount(userId);

        return new ProfileLink(user.getUserSeq(), user.getProfileFileGroupSeq());
    }

    /** 탈퇴하지 않은 계정 조회. */
    private SysUserProfile requireAccount(String userId) {

        return sysUserProfileRepository.findByUserIdAndDelYn(userId, DelYn.N)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    /** 잘못된 문자면 예외. base64 디코드. */
    private byte[] decode(String payload) {

        try {
            return Base64.getDecoder().decode(payload);

        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }
    }

    /** 영문·숫자·밑줄이면 허용. */
    private boolean allowedUserId(String userId) {
        return StringUtils.hasText(userId) && userId.matches("^[A-Za-z0-9_]+$");
    }

    /** JWT subject. 없으면 400. */
    private static String userId(Jwt jwt) {

        String userId = jwt.getSubject();

        if (!StringUtils.hasText(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "user id missing");
        }

        return userId;
    }

    /** Auth 4xx body를 프론트가 그대로 쓰게 전달. */
    private <T> T call(Supplier<T> action) {
        try {
            return action.get();

        } catch (HttpStatusCodeException ex) {
            throw new AuthServerException(ex.getStatusCode(), ex.getResponseBodyAsString());
        }
    }
}
