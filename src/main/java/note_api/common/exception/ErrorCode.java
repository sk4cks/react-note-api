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
    FILE_STORE(HttpStatus.INTERNAL_SERVER_ERROR, "파일 저장에 실패했습니다"),
    FILE_READ(HttpStatus.INTERNAL_SERVER_ERROR, "파일 조회에 실패했습니다"),
    FILE_DELETE(HttpStatus.INTERNAL_SERVER_ERROR, "파일 삭제에 실패했습니다"),
    PROFILE_IMAGE_INVALID(HttpStatus.BAD_REQUEST, "프로필 사진은 jpeg, png, webp만 등록할 수 있습니다"),
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "AI API 키가 없습니다. AI_API_KEY를 설정해 주세요."),
    AI_UPSTREAM(HttpStatus.BAD_GATEWAY, "AI 응답을 받지 못했습니다."),
    MAIL_SCHEDULE_SEND_AT_PAST(HttpStatus.BAD_REQUEST, "예약 시각은 지금 이후로 골라 주세요."),
    MAIL_SCHEDULE_SEND_AT_TOO_FAR(HttpStatus.BAD_REQUEST, "예약 시각은 1년 안으로 골라 주세요."),
    MAIL_SCHEDULE_SENDING_CANCEL(HttpStatus.CONFLICT, "발송 중인 예약은 취소할 수 없습니다."),
    MAIL_SCHEDULE_SENDING_DELETE(HttpStatus.CONFLICT, "발송 중인 예약은 삭제할 수 없습니다."),
    MAIL_MIME_INVALID(HttpStatus.BAD_REQUEST, "메일 내용을 만들지 못했습니다."),
    ACCOUNT_CURRENT_PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST, "현재 비밀번호를 입력해 주세요."),
    ACCOUNT_PHOTO_REQUIRED(HttpStatus.BAD_REQUEST, "저장할 사진이 없습니다."),
    ACCOUNT_PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST, "비밀번호를 입력해 주세요."),
    PASSWORD_RULE(HttpStatus.BAD_REQUEST, "비밀번호는 8자 이상 100자 이하이며 영문, 숫자, 특수문자를 포함해야 합니다."),
    SIGNATURE_LIMIT(HttpStatus.BAD_REQUEST, "서명은 10개까지 추가할 수 있습니다."),
    SIGNATURE_ACTIVE_ONE(HttpStatus.BAD_REQUEST, "사용할 서명은 하나만 고를 수 있습니다."),
    SIGNATURE_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "서명 이름을 입력해 주세요."),
    SIGNATURE_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "서명 이름은 40자까지 입력할 수 있습니다."),
    SIGNATURE_BODY_REQUIRED(HttpStatus.BAD_REQUEST, "서명을 입력해 주세요."),
    SIGNATURE_BODY_TOO_LONG(HttpStatus.BAD_REQUEST, "서명이 너무 깁니다."),
    SIGNATURE_NOT_FOUND(HttpStatus.BAD_REQUEST, "서명을 찾지 못했습니다."),
    SNS_CLAIMS_MISSING(HttpStatus.BAD_REQUEST, "SNS claims missing in token"),
    USER_ID_MISSING(HttpStatus.BAD_REQUEST, "user id missing"),
    PRINCIPAL_REQUIRED(HttpStatus.UNAUTHORIZED, "login required"),
    AUTH_RESPONSE_EMPTY(HttpStatus.BAD_GATEWAY, "인증 서버 응답이 비어 있습니다"),
    TOKEN_EXCHANGE_FAILED(HttpStatus.BAD_GATEWAY, "로그인 토큰을 받지 못했습니다"),
    TOKEN_REFRESH_FAILED(HttpStatus.BAD_GATEWAY, "로그인을 유지하지 못했습니다"),
    GOOGLE_ACCESS_TOKEN_MISSING(HttpStatus.BAD_GATEWAY, "Gmail 접근 토큰을 받지 못했습니다"),
    MAIL_LIST_FAILED(HttpStatus.BAD_GATEWAY, "메일 목록을 불러오지 못했습니다"),
    MAIL_MESSAGE_READ_FAILED(HttpStatus.BAD_GATEWAY, "메일을 불러오지 못했습니다"),
    MAIL_ATTACHMENT_READ_FAILED(HttpStatus.BAD_GATEWAY, "첨부파일을 불러오지 못했습니다"),
    MAIL_SEND_ERROR(HttpStatus.BAD_GATEWAY, "메일을 보내지 못했습니다"),
    MAIL_DRAFT_SAVE_FAILED(HttpStatus.BAD_GATEWAY, "임시보관함에 저장하지 못했습니다"),
    MAIL_DELETE_FAILED(HttpStatus.BAD_GATEWAY, "메일을 삭제하지 못했습니다"),
    MAIL_RESTORE_FAILED(HttpStatus.BAD_GATEWAY, "메일을 복원하지 못했습니다"),
    MAIL_FOLDER_STATS_FAILED(HttpStatus.BAD_GATEWAY, "편지함 정보를 불러오지 못했습니다"),
    MAIL_RECIPIENT_SUGGEST_FAILED(HttpStatus.BAD_GATEWAY, "받는 사람 추천을 불러오지 못했습니다"),
    GMAIL_DRAFT_FAILED(HttpStatus.BAD_GATEWAY, "Gmail 초안을 만들지 못했습니다"),
    GMAIL_REQUEST_INVALID(HttpStatus.BAD_GATEWAY, "Gmail 요청을 만들지 못했습니다"),
    GMAIL_RESPONSE_INVALID(HttpStatus.BAD_GATEWAY, "Gmail 응답을 읽지 못했습니다"),
    MAIL_SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, "예약을 찾지 못했습니다"),
    MAIL_SCHEDULE_ATTACH_MISSING(HttpStatus.INTERNAL_SERVER_ERROR, "예약 첨부파일을 찾지 못했습니다");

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
