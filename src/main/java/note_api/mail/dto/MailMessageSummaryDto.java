package note_api.mail.dto;

import java.util.Map;

public record MailMessageSummaryDto(
        String id,
        String folder,
        String from,
        String fromEmail,
        String to,
        String subject,
        String preview,
        String date,
        boolean unread,
        String localeCode,
        Map<String, Object> localeArgs) {

    /** 일반 메일 목록. 예약 상태 localeCode는 없음. */
    public MailMessageSummaryDto(
            String id,
            String folder,
            String from,
            String fromEmail,
            String to,
            String subject,
            String preview,
            String date,
            boolean unread) {
        this(id, folder, from, fromEmail, to, subject, preview, date, unread, null, null);
    }
}
