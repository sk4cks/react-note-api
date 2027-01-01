package note_api.mail.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.util.StringUtils;

import java.util.List;

public record SendMailRequest(
        @NotEmpty(message = "TO_REQUIRED")
        List<@NotBlank(message = "TO_REQUIRED") @Email(message = "TO_EMAIL_INVALID") String> to,
        List<@NotBlank(message = "CC_INVALID") @Email(message = "CC_EMAIL_INVALID") String> cc,
        List<@NotBlank(message = "BCC_INVALID") @Email(message = "BCC_EMAIL_INVALID") String> bcc,
        @NotBlank(message = "SUBJECT_REQUIRED") String subject,
        @NotBlank(message = "BODY_REQUIRED") String body,
        List<@Valid MailAttachmentRequest> attachments,
        String draftId) {

    /** null 목록은 빈 리스트로, 첨부만 있으면 빈 본문을 HTML 자리로 채우는 정규화. */
    public SendMailRequest {
        to = to == null ? List.of() : List.copyOf(to);
        cc = cc == null ? List.of() : List.copyOf(cc);
        bcc = bcc == null ? List.of() : List.copyOf(bcc);
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        draftId = StringUtils.hasText(draftId) ? draftId : null;
        body = body == null ? "" : body;

        // 첨부만 있어도 보내는 요청. 빈 본문은 MIME 자리만 채움.
        if (!StringUtils.hasText(body) && !attachments.isEmpty()) {
            body = "<p></p>";
        }
    }

    /** draftId 없이 MIME 생성용 요청을 만드는 생성. */
    public SendMailRequest(
            List<String> to,
            List<String> cc,
            List<String> bcc,
            String subject,
            String body,
            List<MailAttachmentRequest> attachments) {
        this(to, cc, bcc, subject, body, attachments, null);
    }

    /** 테스트·단건 발송용. To 한 명, CC/BCC 없음. */
    public SendMailRequest(String to, String subject, String body) {
        this(List.of(to), List.of(), List.of(), subject, body, List.of(), null);
    }

    /** 테스트·단건 발송용. To 한 명 + 첨부. */
    public SendMailRequest(String to, String subject, String body, List<MailAttachmentRequest> attachments) {
        this(List.of(to), List.of(), List.of(), subject, body, attachments, null);
    }
}
