package note_api.mail.dto;

import java.util.List;
import java.util.Map;

public record MailMessageDetailDto(
        String id,
        String threadId,
        String folder,
        String from,
        String fromEmail,
        String to,
        String cc,
        String bcc,
        String subject,
        String preview,
        String body,
        String bodyContentType,
        String date,
        boolean unread,
        List<MailAttachmentDto> attachments,
        String localeCode,
        Map<String, Object> localeArgs) {

    public MailMessageDetailDto {
        cc = cc == null ? "" : cc;
        bcc = bcc == null ? "" : bcc;
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
    }

    /** 일반 메일 상세. 예약 상태 localeCode는 없음. */
    public MailMessageDetailDto(
            String id,
            String threadId,
            String folder,
            String from,
            String fromEmail,
            String to,
            String cc,
            String bcc,
            String subject,
            String preview,
            String body,
            String bodyContentType,
            String date,
            boolean unread,
            List<MailAttachmentDto> attachments) {
        this(
                id,
                threadId,
                folder,
                from,
                fromEmail,
                to,
                cc,
                bcc,
                subject,
                preview,
                body,
                bodyContentType,
                date,
                unread,
                attachments,
                null,
                null);
    }

    /** 읽음 처리 후 unread만 뒤집은 사본. */
    public MailMessageDetailDto asRead() {
        return new MailMessageDetailDto(
                id,
                threadId,
                folder,
                from,
                fromEmail,
                to,
                cc,
                bcc,
                subject,
                preview,
                body,
                bodyContentType,
                date,
                false,
                attachments,
                localeCode,
                localeArgs);
    }
}
