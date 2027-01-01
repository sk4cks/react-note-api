package note_api.mail.ai;

/** 채팅 답변. subject·body가 있을 때만 메일 반영. localeCode가 있으면 화면이 그 코드로 번역. */
public record MailAiChatResponse(String message, String subject, String body, String localeCode) {

    /** localeCode 없이 답변만 넣는 생성. */
    public MailAiChatResponse(String message, String subject, String body) {
        this(message, subject, body, null);
    }
}
