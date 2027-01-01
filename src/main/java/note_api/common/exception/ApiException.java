package note_api.common.exception;

public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Object[] args;

    /** 코드 기본 메시지로 던지는 예외. */
    public ApiException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
        this.args = new Object[0];
    }

    /** {@link ErrorCode#message(Object...)}로 포맷 인자를 채우는 생성. */
    public ApiException(ErrorCode errorCode, Object... args) {
        super(errorCode.message(args));
        this.errorCode = errorCode;
        this.args = args == null ? new Object[0] : args;
    }

    /** 원인 예외를 함께 감싸는 생성. */
    public ApiException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.message(), cause);
        this.errorCode = errorCode;
        this.args = new Object[0];
    }

    /** 응답에 실을 에러 코드 조회. */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** 메시지 포맷에 쓴 인자 조회. */
    public Object[] getArgs() {
        return args;
    }
}
