package note_api.user;

import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 프로필 사진 저장. 로컬은 디렉터리/profile-image, http 주소면 파일 서버 호출. */
@Component
public class ProfileImageStore {

    private static final Logger log = LoggerFactory.getLogger(ProfileImageStore.class);
    private static final Pattern DATA_URL = Pattern.compile(
            "^data:image/(jpeg|png|webp);base64,([A-Za-z0-9+/=]+)$");
    private static final String API_KEY_HEADER = "X-Internal-Api-Key";
    private static final String[] EXTENSIONS = {"jpg", "png", "webp"};
    private static final int MAX_CHARS = 300_000;
    private static final int MAX_BYTES = 200_000;

    private final Path profileDir;
    private final String fileServerUrl;
    private final String internalApiKey;
    private final RestTemplate restTemplate;

    @Autowired
    public ProfileImageStore(
            @Value("${app.file-server-url:${user.home}/files}") String fileServerUrl,
            @Value("${auth-server.internal-api-key:}") String internalApiKey) {
        this(fileServerUrl, internalApiKey, new RestTemplate());
    }

    ProfileImageStore(String fileServerUrl, String internalApiKey, RestTemplate restTemplate) {

        String value = trimTrailingSlash(fileServerUrl);
        boolean remote = value.startsWith("http://") || value.startsWith("https://");
        this.fileServerUrl = remote ? value : "";
        this.profileDir = remote
                ? null
                : Path.of(value).toAbsolutePath().normalize().resolve("profile-image").normalize();
        this.internalApiKey = internalApiKey;
        this.restTemplate = restTemplate;
    }

    /** jpeg/png/webp data URL 저장. 빈 값이면 파일 삭제. */
    public void save(String userId, String image) {

        String stored = image == null ? "" : image.trim();

        if (!StringUtils.hasText(stored)) {
            delete(userId);
            return;
        }

        Matcher matcher = DATA_URL.matcher(stored);

        if (!matcher.matches() || stored.length() > MAX_CHARS || !allowedUserId(userId)) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }

        byte[] bytes = decode(matcher.group(2));

        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }

        String ext = "jpeg".equals(matcher.group(1)) ? "jpg" : matcher.group(1);
        write(userId + "." + ext, bytes);

        for (String other : EXTENSIONS) {
            if (!other.equals(ext)) {
                deleteFile(userId + "." + other);
            }
        }
    }

    /** 프로필 사진 data URL 조회. 없으면 빈 문자열. */
    public String readDataUrl(String userId) {

        if (!allowedUserId(userId)) {
            return "";
        }

        for (String ext : EXTENSIONS) {
            byte[] bytes = read(userId + "." + ext);

            if (bytes != null) {
                String type = "jpg".equals(ext) ? "jpeg" : ext;
                return "data:image/" + type + ";base64," + Base64.getEncoder().encodeToString(bytes);
            }
        }

        return "";
    }

    /** 프로필 사진 파일 삭제. */
    public void delete(String userId) {

        if (!allowedUserId(userId)) {
            return;
        }

        for (String ext : EXTENSIONS) {
            deleteFile(userId + "." + ext);
        }
    }

    private void write(String filename, byte[] bytes) {

        if (remote()) {
            exchange(filename, HttpMethod.PUT, bytes, Void.class);
            return;
        }

        try {
            Files.createDirectories(profileDir);
            Files.write(localFile(filename), bytes);

        } catch (IOException ex) {
            log.error("Profile image write failed: {}", filename, ex);
            throw new ApiException(ErrorCode.PROFILE_IMAGE_STORE, "프로필 사진 저장에 실패했습니다");
        }
    }

    private byte[] read(String filename) {

        if (remote()) {
            ResponseEntity<byte[]> response = exchange(filename, HttpMethod.GET, null, byte[].class);
            return response == null ? null : response.getBody();
        }

        Path path = localFile(filename);

        if (!Files.isRegularFile(path)) {
            return null;
        }

        try {
            return Files.readAllBytes(path);

        } catch (IOException ex) {
            log.error("Profile image read failed: {}", filename, ex);
            throw new ApiException(ErrorCode.PROFILE_IMAGE_STORE, "프로필 사진 조회에 실패했습니다");
        }
    }

    private void deleteFile(String filename) {

        if (remote()) {
            exchange(filename, HttpMethod.DELETE, null, Void.class);
            return;
        }

        try {
            Files.deleteIfExists(localFile(filename));

        } catch (IOException ex) {
            log.error("Profile image delete failed: {}", filename, ex);
            throw new ApiException(ErrorCode.PROFILE_IMAGE_STORE, "프로필 사진 삭제에 실패했습니다");
        }
    }

    private <T> ResponseEntity<T> exchange(String filename, HttpMethod method, byte[] body, Class<T> type) {

        HttpHeaders headers = new HttpHeaders();
        headers.set(API_KEY_HEADER, internalApiKey);

        if (body != null) {
            headers.setContentType(mediaType(filename));
        }

        try {
            return restTemplate.exchange(
                    fileServerUrl + "/files/profile-image/" + filename,
                    method,
                    new HttpEntity<>(body, headers),
                    type);

        } catch (HttpClientErrorException.NotFound ex) {
            if (method == HttpMethod.PUT) {
                throw new ApiException(ErrorCode.PROFILE_IMAGE_STORE, "프로필 사진 저장에 실패했습니다");
            }

            return null;

        } catch (RestClientException ex) {
            log.error("File server call failed: {} {}", method, filename, ex);
            throw new ApiException(ErrorCode.PROFILE_IMAGE_STORE, failureMessage(method));
        }
    }

    private byte[] decode(String payload) {

        try {
            return Base64.getDecoder().decode(payload);

        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }
    }

    private boolean allowedUserId(String userId) {
        return StringUtils.hasText(userId) && userId.matches("^[A-Za-z0-9_]+$");
    }

    private boolean remote() {
        return StringUtils.hasText(fileServerUrl);
    }

    private String failureMessage(HttpMethod method) {

        if (method == HttpMethod.GET) {
            return "프로필 사진 조회에 실패했습니다";
        }

        if (method == HttpMethod.DELETE) {
            return "프로필 사진 삭제에 실패했습니다";
        }

        return "프로필 사진 저장에 실패했습니다";
    }

    private MediaType mediaType(String filename) {

        if (filename.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }

        if (filename.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }

        return MediaType.IMAGE_JPEG;
    }

    private Path localFile(String filename) {

        Path path = profileDir.resolve(filename).normalize();

        if (!path.startsWith(profileDir)) {
            throw new ApiException(ErrorCode.PROFILE_IMAGE_INVALID);
        }

        return path;
    }

    private String trimTrailingSlash(String url) {

        if (!StringUtils.hasText(url)) {
            return "";
        }

        String trimmed = url.trim();

        if (trimmed.endsWith("/")) {
            return trimmed.substring(0, trimmed.length() - 1);
        }

        return trimmed;
    }
}
