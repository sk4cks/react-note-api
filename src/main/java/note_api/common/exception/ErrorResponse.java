package note_api.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

public record ErrorResponse(String code, String localeCode, String message, Map<String, Object> localeArgs) {

    /** localeArgs 없이 code·localeCode·message만 넣는 생성. */
    public ErrorResponse(String code, String localeCode, String message) {
        this(code, localeCode, message, null);
    }

    /** ApiException의 코드 이름을 code·localeCode로, 메시지·번역 인자를 응답 본문으로 변환. */
    public static ErrorResponse from(ApiException ex) {
        String code = ex.getErrorCode().name();

        return new ErrorResponse(code, code, ex.getMessage(), localeArgs(ex));
    }

    /** 첨부 한도처럼 번역에 숫자가 필요한 코드만 localeArgs로 변환. */
    private static Map<String, Object> localeArgs(ApiException ex) {
        Object[] args = ex.getArgs();

        if (args == null || args.length == 0) {
            return null;
        }

        if (ex.getErrorCode() == ErrorCode.MAIL_ATTACHMENT_TOO_MANY) {
            Map<String, Object> localeArgs = new LinkedHashMap<>();
            localeArgs.put("count", args[0]);
            return localeArgs;
        }

        if (ex.getErrorCode() == ErrorCode.MAIL_ATTACHMENT_TOO_LARGE) {
            Map<String, Object> localeArgs = new LinkedHashMap<>();
            localeArgs.put("mb", args[0]);
            return localeArgs;
        }

        return null;
    }
}
