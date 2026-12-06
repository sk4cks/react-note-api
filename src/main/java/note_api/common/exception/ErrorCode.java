package note_api.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    MAIL_GOOGLE_NOT_LINKED(HttpStatus.FORBIDDEN, "Google login with Gmail scope is required"),
    MAIL_MAILBOX_NOT_FOUND(HttpStatus.NOT_FOUND, "Mailbox credentials not found for user: %s"),
    MAIL_ATTACHMENT_TOO_MANY(HttpStatus.BAD_REQUEST, "첨부파일은 최대 %d개까지 가능합니다."),
    MAIL_ATTACHMENT_TOO_LARGE(HttpStatus.BAD_REQUEST, "이미지와 첨부파일을 합쳐 %dMB를 넘을 수 없습니다."),
    MAIL_ATTACHMENT_EMPTY(HttpStatus.BAD_REQUEST, "첨부파일 내용이 없습니다."),
    MAIL_ATTACHMENT_ENCODING(HttpStatus.BAD_REQUEST, "첨부파일 인코딩이 올바르지 않습니다."),
    MAIL_ATTACHMENT_FILENAME(HttpStatus.BAD_REQUEST, "첨부파일 이름이 없습니다."),
    MAIL_MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "Message not found: %s"),
    MAIL_ATTACHMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Attachment not found: %s"),
    FILE_INVALID(HttpStatus.BAD_REQUEST, "파일 경로가 올바르지 않습니다"),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "파일 행이 없습니다"),
    FILE_GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "파일 그룹이 없습니다"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "계정이 없습니다"),
    FILE_STORE(HttpStatus.INTERNAL_SERVER_ERROR, "%s"),
    PROFILE_IMAGE_INVALID(HttpStatus.BAD_REQUEST, "프로필 사진은 jpeg, png, webp만 등록할 수 있습니다"),
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "AI API 키가 없습니다. AI_API_KEY를 설정해 주세요."),
    AI_UPSTREAM(HttpStatus.BAD_GATEWAY, "AI 응답을 받지 못했습니다.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    /** HTTP 상태 조회. */
    public HttpStatus getStatus() {
        return status;
    }

    /** 플레이스홀더가 없는 기본 메시지. */
    public String message() {
        return defaultMessage;
    }

    /** {@link String#format} 인자를 채워 넣은 메시지. */
    public String message(Object... args) {
        return args == null || args.length == 0 ? defaultMessage : String.format(defaultMessage, args);
    }
}
