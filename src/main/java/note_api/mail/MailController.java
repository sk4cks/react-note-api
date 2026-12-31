package note_api.mail;

import note_api.mail.dto.MailAttachmentContent;
import note_api.mail.dto.MailFolderDto;
import note_api.mail.dto.MailMessageDetailDto;
import note_api.mail.dto.MailMessageListDto;
import note_api.mail.dto.DeleteMessagesRequest;
import note_api.mail.dto.MailDraftResponse;
import note_api.mail.dto.RestoreMessagesRequest;
import note_api.mail.dto.SaveDraftRequest;
import note_api.mail.ai.MailAiTrainLog;
import note_api.mail.dto.SendMailRequest;
import note_api.mail.dto.MailScheduleResponse;
import note_api.mail.dto.ScheduleMailRequest;
import note_api.mail.schedule.MailScheduleService;
import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 프론트 메일 API — 목록·상세·첨부·발송·폴더 건수. 예약편지함(scheduled)은 예약 서비스로 분기. */
@RestController
@RequestMapping("/api/mail")
@RequiredArgsConstructor
public class MailController {

    private final MailService mailService;
    private final MailScheduleService mailScheduleService;
    private final MailAiTrainLog mailAiTrainLog;

    /** 폴더 메일 목록. */
    @GetMapping("/messages")
    public MailMessageListDto listMessages(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "folder", defaultValue = "inbox") String folder,
            @RequestParam(name = "pageToken", required = false) String pageToken) {
        if (isScheduled(folder)) {
            return mailScheduleService.list(jwt.getSubject());
        }

        return mailService.listMessages(jwt.getSubject(), folder, pageToken);
    }

    /** 메일 한 통. IMAP은 folder가 필요한 상세 조회. */
    @GetMapping("/messages/{id}")
    public MailMessageDetailDto getMessage(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @RequestParam(name = "folder", defaultValue = "inbox") String folder) {
        if (isScheduled(folder)) {
            return mailScheduleService.detail(jwt.getSubject(), id);
        }

        return mailService.getMessage(jwt.getSubject(), folder, id);
    }

    /** 첨부 다운로드. */
    @GetMapping("/messages/{id}/attachments/{attachmentId}")
    public ResponseEntity<byte[]> getAttachment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @PathVariable("attachmentId") String attachmentId,
            @RequestParam(name = "folder", defaultValue = "inbox") String folder) {
        MailAttachmentContent attachment = isScheduled(folder)
                ? mailScheduleService.attachment(jwt.getSubject(), id, attachmentId)
                : mailService.getAttachment(jwt.getSubject(), folder, id, attachmentId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(attachment.filename(), StandardCharsets.UTF_8)
                .build();

        // 브라우저가 파일명으로 저장하게 Content-Disposition을 붙이는 다운로드.
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .body(attachment.content());
    }

    /** 메일 원본 .eml 다운로드. 파일 이름은 프론트가 제목으로 붙이는 다운로드. */
    @GetMapping("/messages/{id}/raw")
    public ResponseEntity<byte[]> getRawMessage(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @RequestParam(name = "folder", defaultValue = "inbox") String folder) {

        // 예약 순번은 메일 서버 id가 아니라 원본 없음.
        if (isScheduled(folder)) {
            throw new ApiException(ErrorCode.MAIL_MESSAGE_NOT_FOUND, id);
        }

        byte[] raw = mailService.getRawMessage(jwt.getSubject(), folder, id);
        ContentDisposition disposition = ContentDisposition.attachment().filename("mail.eml").build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType("message/rfc822"))
                .body(raw);
    }

    /** 편지함 건수(뱃지). */
    @GetMapping("/folders")
    public List<MailFolderDto> getFolders(@AuthenticationPrincipal Jwt jwt) {

        List<MailFolderDto> folders = new ArrayList<>(mailService.getFolderStats(jwt.getSubject()));
        folders.add(mailScheduleService.folder(jwt.getSubject()));

        return folders;
    }

    /** 메일 발송. */
    @PostMapping("/send")
    public void sendMail(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SendMailRequest request) {
        mailService.sendMessage(jwt.getSubject(), request);
        mailAiTrainLog.record(jwt.getSubject(), request);
    }

    /** 보내기 예약. 발송과 같은 검사 후 예약편지함에 저장. */
    @PostMapping("/schedules")
    public MailScheduleResponse scheduleMail(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ScheduleMailRequest request) {
        return mailScheduleService.schedule(jwt.getSubject(), request);
    }

    /** 예약을 임시보관함 초안으로 옮기는 취소. 새 초안 id 반환. */
    @PostMapping("/schedules/{id}/cancel")
    public MailDraftResponse cancelSchedule(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") String id) {
        return mailScheduleService.cancel(jwt.getSubject(), id);
    }

    /** 임시저장. 받는 사람·제목·본문이 비어도 되는 저장. */
    @PostMapping("/drafts")
    public MailDraftResponse saveDraft(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SaveDraftRequest request) {
        return mailService.saveDraft(jwt.getSubject(), request);
    }

    /** 휴지통이 아니면 휴지통으로 옮기는 메일 삭제. */
    @PostMapping("/messages/delete")
    public void deleteMessages(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteMessagesRequest request) {
        if (isScheduled(request.folder())) {
            mailScheduleService.discard(jwt.getSubject(), request.ids());
            return;
        }

        mailService.deleteMessages(jwt.getSubject(), request.folder(), request.ids());
    }

    /** 휴지통 메일을 원래 편지함으로 되돌리는 복원. */
    @PostMapping("/messages/restore")
    public void restoreMessages(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RestoreMessagesRequest request) {
        mailService.restoreMessages(jwt.getSubject(), request.ids());
    }

    /** 예약편지함 폴더면 true. */
    private static boolean isScheduled(String folder) {
        return MailScheduleService.FOLDER.equals(folder);
    }
}
