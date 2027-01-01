package note_api.mail.schedule;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import note_api.common.constants.DelYn;
import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import note_api.file.FileService;
import note_api.file.FileStore;
import note_api.file.StoredFile;
import note_api.mail.MailMimeFactory;
import note_api.mail.MailPreviewText;
import note_api.mail.MailService;
import note_api.mail.dto.MailAttachmentContent;
import note_api.mail.dto.MailAttachmentDto;
import note_api.mail.dto.MailAttachmentRequest;
import note_api.mail.dto.MailDraftResponse;
import note_api.mail.dto.MailFolderDto;
import note_api.mail.dto.MailMessageDetailDto;
import note_api.mail.dto.MailMessageListDto;
import note_api.mail.dto.MailMessageSummaryDto;
import note_api.mail.dto.MailScheduleResponse;
import note_api.mail.dto.SaveDraftRequest;
import note_api.mail.dto.ScheduleMailRequest;
import note_api.mail.dto.SendMailRequest;
import note_api.user.SysUserProfile;
import note_api.user.SysUserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;

/** 보내기 예약 저장·예약편지함 조회·취소와 스케줄러 발송 상태 처리. 첨부는 공통 파일 저장. */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailScheduleService {

    /** 예약편지함 폴더 id. */
    public static final String FOLDER = "scheduled";

    private static final String FOLDER_LABEL = "예약편지함";
    private static final String FILE_DIR = "mail-schedule";
    private static final Duration MAX_AHEAD = Duration.ofDays(365);
    private static final int MAX_CONTENT_TYPE = 100;
    private static final int PREVIEW_LENGTH = 120;
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final MailScheduleRepository mailScheduleRepository;
    private final SysUserProfileRepository sysUserProfileRepository;
    private final FileService fileService;
    private final FileStore fileStore;
    private final MailService mailService;
    private final TransactionTemplate transactionTemplate;

    /** 발송 시각에 보낼 계정 아이디와 메일. */
    public record ScheduledSend(String userId, SendMailRequest request) {
    }

    /** 메일 내용을 검사해 예약 저장 후, 초안에서 왔으면 그 초안 삭제. */
    public MailScheduleResponse schedule(String principal, ScheduleMailRequest request) {

        SendMailRequest mail = request.mail();
        Instant sendAt = request.sendAt().toInstant();
        Instant now = Instant.now();

        if (!sendAt.isAfter(now)) {
            throw new ApiException(ErrorCode.MAIL_SCHEDULE_SEND_AT_PAST);
        }

        if (sendAt.isAfter(now.plus(MAX_AHEAD))) {
            throw new ApiException(ErrorCode.MAIL_SCHEDULE_SEND_AT_TOO_FAR);
        }

        // 발송 때와 같은 첨부 개수·용량·인코딩 검사.
        checkMime(mail);
        SysUserProfile user = requireAccount(principal);
        List<String> written = new ArrayList<>();
        Long scheduleSeq;

        try {
            scheduleSeq = transactionTemplate.execute(status -> save(user, mail, sendAt, written));

        } catch (RuntimeException ex) {
            written.forEach(this::deleteFileQuietly);
            throw ex;
        }

        // 예약이 저장된 뒤에만 초안 삭제. 실패해도 예약은 유지.
        try {
            mailService.deleteDraft(principal, mail.draftId());

        } catch (RuntimeException ex) {
            log.warn("Failed to delete draft {} after schedule {}", mail.draftId(), scheduleSeq, ex);
        }

        return new MailScheduleResponse(String.valueOf(scheduleSeq));
    }

    /** 예약편지함 목록. 발송 시각 오름차순. */
    @Transactional(readOnly = true)
    public MailMessageListDto list(String principal) {

        Optional<SysUserProfile> user = findAccount(principal);

        if (user.isEmpty()) {
            return new MailMessageListDto(List.of(), null);
        }

        List<MailMessageSummaryDto> messages = mailScheduleRepository
                .findByUserSeqAndDelYnAndStatusInOrderBySendAtAsc(
                        user.get().getUserSeq(), DelYn.N, MailScheduleStatus.VISIBLE)
                .stream()
                .map(this::toSummary)
                .toList();

        return new MailMessageListDto(messages, null);
    }

    /** 예약 한 건. 발송중·실패면 localeCode로 상태를 알림. */
    @Transactional(readOnly = true)
    public MailMessageDetailDto detail(String principal, String id) {

        MailSchedule schedule = requireVisible(principal, id);
        List<MailAttachmentDto> attachments = attachments(schedule).stream()
                .map(file -> new MailAttachmentDto(
                        String.valueOf(file.fileSeq()), file.originName(), file.contentType(), file.fileSize()))
                .toList();

        return new MailMessageDetailDto(
                id,
                null,
                FOLDER,
                "",
                "",
                display(schedule.getToEmails()),
                display(schedule.getCcEmails()),
                display(schedule.getBccEmails()),
                schedule.getSubject(),
                preview(schedule.getBody()),
                schedule.getBody(),
                "text/html",
                format(schedule.getSendAt()),
                false,
                attachments,
                statusLocaleCode(schedule),
                statusLocaleArgs(schedule));
    }

    /** 예약 첨부 한 개 바이트 조회. */
    @Transactional(readOnly = true)
    public MailAttachmentContent attachment(String principal, String id, String attachmentId) {

        MailSchedule schedule = requireVisible(principal, id);
        StoredFile file = attachments(schedule).stream()
                .filter(item -> String.valueOf(item.fileSeq()).equals(attachmentId))
                .findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.MAIL_ATTACHMENT_NOT_FOUND, attachmentId));
        byte[] bytes = fileStore.read(file.filePath());

        if (bytes == null) {
            throw new ApiException(ErrorCode.MAIL_ATTACHMENT_NOT_FOUND, attachmentId);
        }

        return new MailAttachmentContent(file.originName(), file.contentType(), bytes);
    }

    /** 예약편지함 뱃지 건수. 계정이 없으면 0. */
    @Transactional(readOnly = true)
    public MailFolderDto folder(String principal) {

        long count = findAccount(principal)
                .map(user -> mailScheduleRepository.countByUserSeqAndDelYnAndStatusIn(
                        user.getUserSeq(), DelYn.N, MailScheduleStatus.VISIBLE))
                .orElse(0L);

        return new MailFolderDto(FOLDER, FOLDER_LABEL, (int) count);
    }

    /** 대기·실패 예약을 임시보관함 초안으로 옮기는 취소. 초안 저장이 실패하면 예약 유지. */
    public MailDraftResponse cancel(String principal, String id) {

        MailSchedule schedule = requireVisible(principal, id);
        String previousStatus = schedule.getStatus();

        if (!changeStatus(schedule.getScheduleSeq(), MailScheduleStatus.CANCELABLE, MailScheduleStatus.CANCELED)) {
            throw new ApiException(ErrorCode.MAIL_SCHEDULE_SENDING_CANCEL);
        }

        String draftId;

        try {
            draftId = mailService.saveDraft(principal, toDraft(schedule)).id();

        } catch (RuntimeException ex) {
            changeStatus(schedule.getScheduleSeq(), List.of(MailScheduleStatus.CANCELED), previousStatus);
            throw ex;
        }

        close(schedule.getScheduleSeq(), true);

        return new MailDraftResponse(draftId);
    }

    /** 대기·실패 예약을 초안으로 저장한 뒤 휴지통으로 옮기는 삭제. 발송 중인 예약이 있으면 거기서 멈춤. */
    public void discard(String principal, List<String> ids) {

        for (String id : ids) {
            MailSchedule schedule = requireVisible(principal, id);
            String previousStatus = schedule.getStatus();

            if (!changeStatus(schedule.getScheduleSeq(), MailScheduleStatus.CANCELABLE, MailScheduleStatus.CANCELED)) {
                throw new ApiException(ErrorCode.MAIL_SCHEDULE_SENDING_DELETE);
            }

            String draftId;

            try {
                draftId = mailService.saveDraft(principal, toDraft(schedule)).id();

            } catch (RuntimeException ex) {
                changeStatus(schedule.getScheduleSeq(), List.of(MailScheduleStatus.CANCELED), previousStatus);
                throw ex;
            }

            try {
                mailService.deleteMessages(principal, "draft", List.of(draftId));

            } catch (RuntimeException ex) {
                mailService.deleteDraft(principal, draftId);
                changeStatus(schedule.getScheduleSeq(), List.of(MailScheduleStatus.CANCELED), previousStatus);
                throw ex;
            }

            close(schedule.getScheduleSeq(), true);
        }
    }

    /** 탈퇴 전 대기·실패 예약 전부 취소. 계정이 없으면 넘어감. */
    public void cancelAll(String userId) {

        Optional<SysUserProfile> user = findAccount(userId);

        if (user.isEmpty()) {
            return;
        }

        List<MailSchedule> schedules = mailScheduleRepository.findByUserSeqAndDelYnAndStatusInOrderBySendAtAsc(
                user.get().getUserSeq(), DelYn.N, MailScheduleStatus.CANCELABLE);

        for (MailSchedule schedule : schedules) {
            if (changeStatus(schedule.getScheduleSeq(), MailScheduleStatus.CANCELABLE, MailScheduleStatus.CANCELED)) {
                close(schedule.getScheduleSeq(), true);
            }
        }
    }

    /** 발송 시각이 지난 대기 예약 순번. 최대 50건. */
    public List<Long> dueScheduleSeqs() {

        return mailScheduleRepository
                .findTop50ByStatusAndDelYnAndSendAtLessThanEqualOrderBySendAtAsc(
                        MailScheduleStatus.WAIT, DelYn.N, Instant.now())
                .stream()
                .map(MailSchedule::getScheduleSeq)
                .toList();
    }

    /** 대기 예약을 발송중으로 선점. 다른 곳이 먼저 바꿨으면 false. */
    public boolean claimSending(Long scheduleSeq) {
        return changeStatus(scheduleSeq, List.of(MailScheduleStatus.WAIT), MailScheduleStatus.SENDING);
    }

    /** 발송중 예약의 계정 아이디와 메일 조회. 탈퇴 계정이면 예외. */
    @Transactional(readOnly = true)
    public ScheduledSend loadSend(Long scheduleSeq) {

        MailSchedule schedule = mailScheduleRepository.findById(scheduleSeq)
                .orElseThrow(() -> new ApiException(ErrorCode.MAIL_SCHEDULE_NOT_FOUND));
        SysUserProfile user = sysUserProfileRepository.findById(schedule.getUserSeq())
                .filter(item -> !DelYn.isDeleted(item.getDelYn()))
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        return new ScheduledSend(user.getUserId(), toSend(schedule));
    }

    /** 발송 완료 표시 후 예약 첨부 삭제. 보낸편지함에 원본이 남는 정리. */
    public void markSent(Long scheduleSeq) {
        close(scheduleSeq, false);
    }

    /** 발송 실패 표시. 첨부는 취소 때 초안으로 옮기게 유지. */
    public void markFailed(Long scheduleSeq, String reason) {
        transactionTemplate.executeWithoutResult(status -> mailScheduleRepository.findById(scheduleSeq)
                .ifPresent(schedule -> schedule.markFailed(reason)));
    }

    /** 서버가 멈춰 발송중에 남은 예약을 실패로 바꾸는 정리. 보냈는지 몰라 다시 보내지 않음. */
    public int failStuckSending() {

        Integer count = transactionTemplate.execute(status -> {
            List<MailSchedule> schedules = mailScheduleRepository.findByStatusAndDelYn(
                    MailScheduleStatus.SENDING, DelYn.N);

            for (MailSchedule schedule : schedules) {
                schedule.markFailed("MAIL_SCHEDULE_STUCK");
            }

            return schedules.size();
        });

        return count == null ? 0 : count;
    }

    /** 예약 행과 첨부 행 저장, 첨부 바이트 쓰기. 쓴 경로는 written에 모음. */
    private Long save(SysUserProfile user, SendMailRequest mail, Instant sendAt, List<String> written) {

        MailSchedule schedule = mailScheduleRepository.save(MailSchedule.create(
                user.getUserSeq(),
                join(mail.to()),
                join(mail.cc()),
                join(mail.bcc()),
                mail.subject(),
                mail.body(),
                sendAt));

        if (mail.attachments().isEmpty()) {
            return schedule.getScheduleSeq();
        }

        long fileGroupSeq = fileService.createGroup(user.getUserSeq());
        schedule.assignAttachFileGroup(fileGroupSeq);

        for (MailAttachmentRequest attachment : mail.attachments()) {
            byte[] bytes = Base64.getMimeDecoder().decode(attachment.contentBase64());
            String path = FILE_DIR + "/" + user.getUserId() + "/" + schedule.getScheduleSeq() + "/" + UUID.randomUUID();
            fileStore.write(path, bytes);
            written.add(path);
            fileService.add(
                    fileGroupSeq,
                    path,
                    attachment.filename(),
                    contentType(attachment.contentType()),
                    bytes.length,
                    user.getUserSeq());
        }

        return schedule.getScheduleSeq();
    }

    /** 취소·완료 마무리. 완료가 아니면 행도 삭제. 첨부 행을 지운 뒤 커밋되면 바이트 삭제. */
    private void close(Long scheduleSeq, boolean delete) {

        List<String> paths = transactionTemplate.execute(status -> {
            MailSchedule schedule = mailScheduleRepository.findById(scheduleSeq)
                    .orElseThrow(() -> new ApiException(ErrorCode.MAIL_SCHEDULE_NOT_FOUND));
            List<String> removed = new ArrayList<>();

            for (StoredFile file : attachments(schedule)) {
                fileService.delete(file.fileSeq(), schedule.getUserSeq());
                removed.add(file.filePath());
            }

            if (delete) {
                schedule.softDelete(schedule.getUserSeq());
            } else {
                schedule.markSent();
            }

            return removed;
        });

        if (paths != null) {
            paths.forEach(this::deleteFileQuietly);
        }
    }

    /** 현재 상태가 from 중 하나면 to로 변경. 바뀌면 true. */
    private boolean changeStatus(Long scheduleSeq, Collection<String> from, String to) {

        Boolean changed = transactionTemplate.execute(status -> {
            Optional<MailSchedule> found =
                    mailScheduleRepository.findByScheduleSeqAndDelYn(scheduleSeq, DelYn.N);

            if (found.isEmpty()) {
                return false;
            }

            MailSchedule schedule = found.get();

            if (!from.contains(schedule.getStatus())) {
                return false;
            }

            schedule.changeStatus(to);

            return true;
        });

        return Boolean.TRUE.equals(changed);
    }

    /** 발송 요청으로 변환. 초안 id는 없음. */
    private SendMailRequest toSend(MailSchedule schedule) {
        return new SendMailRequest(
                split(schedule.getToEmails()),
                split(schedule.getCcEmails()),
                split(schedule.getBccEmails()),
                schedule.getSubject(),
                schedule.getBody(),
                attachmentRequests(schedule),
                null);
    }

    /** 새 초안 저장 요청으로 변환. */
    private SaveDraftRequest toDraft(MailSchedule schedule) {
        return new SaveDraftRequest(
                null,
                split(schedule.getToEmails()),
                split(schedule.getCcEmails()),
                split(schedule.getBccEmails()),
                schedule.getSubject(),
                schedule.getBody(),
                attachmentRequests(schedule));
    }

    /** 저장한 첨부를 base64 요청으로 읽기. 바이트가 없으면 예외. */
    private List<MailAttachmentRequest> attachmentRequests(MailSchedule schedule) {

        List<MailAttachmentRequest> requests = new ArrayList<>();

        for (StoredFile file : attachments(schedule)) {
            byte[] bytes = fileStore.read(file.filePath());

            if (bytes == null) {
                throw new ApiException(ErrorCode.MAIL_SCHEDULE_ATTACH_MISSING);
            }

            requests.add(new MailAttachmentRequest(
                    file.originName(), file.contentType(), Base64.getEncoder().encodeToString(bytes)));
        }

        return requests;
    }

    /** 예약 첨부 행 목록. 그룹이 없으면 빈 목록. */
    private List<StoredFile> attachments(MailSchedule schedule) {

        if (schedule.getAttachFileGroupSeq() == null) {
            return List.of();
        }

        return fileService.list(schedule.getAttachFileGroupSeq());
    }

    /** 내 예약편지함에 보이는 예약 한 건. 없으면 404. */
    private MailSchedule requireVisible(String principal, String id) {

        long scheduleSeq;

        try {
            scheduleSeq = Long.parseLong(id);

        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.MAIL_MESSAGE_NOT_FOUND, id);
        }

        SysUserProfile user = requireAccount(principal);

        return mailScheduleRepository.findByScheduleSeqAndUserSeqAndDelYn(scheduleSeq, user.getUserSeq(), DelYn.N)
                .filter(schedule -> MailScheduleStatus.VISIBLE.contains(schedule.getStatus()))
                .orElseThrow(() -> new ApiException(ErrorCode.MAIL_MESSAGE_NOT_FOUND, id));
    }

    /** 목록 한 줄. preview는 본문, 발송중·실패는 localeCode. */
    private MailMessageSummaryDto toSummary(MailSchedule schedule) {

        return new MailMessageSummaryDto(
                String.valueOf(schedule.getScheduleSeq()),
                FOLDER,
                "",
                "",
                display(schedule.getToEmails()),
                schedule.getSubject(),
                preview(schedule.getBody()),
                format(schedule.getSendAt()),
                false,
                statusLocaleCode(schedule),
                statusLocaleArgs(schedule));
    }

    /** 발송중·실패 localeCode. 대기면 없음. */
    private static String statusLocaleCode(MailSchedule schedule) {

        if (MailScheduleStatus.SENDING.equals(schedule.getStatus())) {
            return "SCHEDULE_SENDING";
        }

        if (MailScheduleStatus.FAILED.equals(schedule.getStatus())) {
            String reason = StringUtils.hasText(schedule.getFailReason())
                    ? schedule.getFailReason()
                    : "MAIL_SCHEDULE_UNKNOWN";
            int split = reason.indexOf(':');

            return split > 0 ? reason.substring(0, split) : reason;
        }

        return null;
    }

    /** 첨부 한도처럼 번역에 숫자가 필요한 localeArgs. */
    private static Map<String, Object> statusLocaleArgs(MailSchedule schedule) {

        if (!MailScheduleStatus.FAILED.equals(schedule.getStatus())
                || !StringUtils.hasText(schedule.getFailReason())) {
            return null;
        }

        String reason = schedule.getFailReason();
        int split = reason.indexOf(':');

        if (split < 0) {
            return null;
        }

        String localeCode = reason.substring(0, split);
        String value = reason.substring(split + 1);
        Map<String, Object> localeArgs = new LinkedHashMap<>();

        if ("MAIL_SCHEDULE_FAIL_ATTACH_MANY".equals(localeCode)) {
            localeArgs.put("count", value);
            return localeArgs;
        }

        if ("MAIL_SCHEDULE_FAIL_ATTACH_LARGE".equals(localeCode)) {
            localeArgs.put("mb", value);
            return localeArgs;
        }

        return null;
    }

    /** 태그를 벗긴 본문 앞 120자 미리보기. */
    private static String preview(String body) {

        String text = MailPreviewText.compactHtml((body == null ? "" : body).replaceAll("<[^>]+>", " "));

        return text.length() > PREVIEW_LENGTH ? text.substring(0, PREVIEW_LENGTH) : text;
    }

    /** 발송 때와 같은 MIME 조립 검사. 서버 연결 없이 메모리에서만 조립. */
    private static void checkMime(SendMailRequest mail) {
        try {
            MailMimeFactory.create(Session.getInstance(new Properties()), null, mail);

        } catch (MessagingException ex) {
            throw new ApiException(ErrorCode.MAIL_MIME_INVALID);
        }
    }

    /** 비었거나 너무 길면 octet-stream인 첨부 종류. */
    private static String contentType(String contentType) {

        if (!StringUtils.hasText(contentType) || contentType.trim().length() > MAX_CONTENT_TYPE) {
            return "application/octet-stream";
        }

        return contentType.trim();
    }

    /** 주소 목록을 쉼표로 이은 저장 값. */
    private static String join(List<String> emails) {
        return String.join(",", emails);
    }

    /** 저장 값을 주소 목록으로 나누기. */
    private static List<String> split(String emails) {

        if (!StringUtils.hasText(emails)) {
            return List.of();
        }

        return Arrays.stream(emails.split(",")).map(String::trim).filter(StringUtils::hasText).toList();
    }

    /** 화면용 주소 글. 쉼표 뒤 한 칸. */
    private static String display(String emails) {
        return String.join(", ", split(emails));
    }

    /** 발송 시각 ISO-8601 글. IMAP 목록과 같은 UTC 표기. */
    private static String format(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC).format(ISO);
    }

    /** 탈퇴하지 않은 계정. 없으면 빈 값. */
    private Optional<SysUserProfile> findAccount(String userId) {

        if (!StringUtils.hasText(userId)) {
            return Optional.empty();
        }

        return sysUserProfileRepository.findByUserIdAndDelYn(userId, DelYn.N);
    }

    /** 탈퇴하지 않은 계정. 없으면 404. */
    private SysUserProfile requireAccount(String userId) {
        return findAccount(userId).orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    /** 바이트 삭제. 실패해도 로그만 남기는 정리. */
    private void deleteFileQuietly(String path) {
        try {
            fileStore.delete(path);

        } catch (RuntimeException ex) {
            log.warn("Failed to delete mail schedule file {}", path, ex);
        }
    }
}
