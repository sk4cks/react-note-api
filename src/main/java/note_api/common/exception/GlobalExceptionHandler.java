package note_api.common.exception;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    /** Auth JSON 파싱용 ObjectMapper 주입. */
    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** ApiException의 status와 code·message를 ErrorResponse로 반환. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getErrorCode().getStatus())
                .body(ErrorResponse.from(ex));
    }

    /** 필드 검증 실패를 칸별 메시지로 모아 400 응답. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), describeFieldError(fieldError));
        }

        String message = errors.values().stream()
                .findFirst()
                .orElse("요청 값이 올바르지 않습니다");

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ValidationErrorResponse("VALIDATION_FAILED", message, errors));
    }

    /** 상태 예외의 사유를 message로 반환. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException ex) {

        String message = StringUtils.hasText(ex.getReason())
                ? ex.getReason()
                : "요청을 처리하지 못했습니다.";

        return ResponseEntity.status(ex.getStatusCode())
                .body(new ErrorResponse("REQUEST_FAILED", message));
    }

    /** 기본 "공백일 수 없습니다" 대신 어느 칸인지 밝히는 메시지. */
    private static String describeFieldError(FieldError fieldError) {
        String raw = fieldError.getDefaultMessage();

        if (StringUtils.hasText(raw) && !isGenericBlankMessage(raw)) {
            return raw;
        }

        return blankMessage(fieldError.getField());
    }

    /** 남아 있는 Auth 영문 실패를 화면 문구로 바꿈. */
    private static String readableAuthMessage(String message) {

        if (message.startsWith("Mailcow API unavailable")) {
            return "메일 서버에 연결하지 못했습니다.";
        }

        return message;
    }

    /** 메시지가 없는 Auth 코드의 화면 문구. */
    private static String authMessage(String code) {

        return switch (code) {
            case "INVALID_CREDENTIALS" -> "현재 비밀번호가 올바르지 않습니다.";
            case "MAILCOW_ERROR" -> "메일 서버 처리에 실패했습니다.";
            default -> "요청을 처리하지 못했습니다.";
        };
    }

    /** Bean Validation 기본 공백 문구인지 확인. */
    private static boolean isGenericBlankMessage(String raw) {
        String normalized = raw.trim();

        return "공백일 수 없습니다".equals(normalized)
                || "비어 있을 수 없습니다".equals(normalized)
                || "널이어서는 안됩니다".equals(normalized)
                || "must not be blank".equalsIgnoreCase(normalized)
                || "must not be empty".equalsIgnoreCase(normalized)
                || "must not be null".equalsIgnoreCase(normalized);
    }

    /** 필드 이름에 맞는 빈 값 안내 문구. */
    private static String blankMessage(String field) {
        String leaf = field;
        int dot = leaf.lastIndexOf('.');

        if (dot >= 0) {
            leaf = leaf.substring(dot + 1);
        }

        leaf = leaf.replaceAll("\\[\\d+\\]", "");

        return switch (leaf) {
            case "body" -> "본문을 입력해 주세요.";
            case "subject" -> "제목을 입력해 주세요.";
            case "to" -> "받는 사람을 입력해 주세요.";
            case "cc" -> "참조 이메일을 입력해 주세요.";
            case "bcc" -> "숨은참조 이메일을 입력해 주세요.";
            case "filename" -> "첨부 파일 이름이 없습니다.";
            case "contentBase64" -> "첨부 파일 내용이 없습니다.";
            default -> "값을 입력해 주세요.";
        };
    }

    /**
     * Auth Server 4xx/5xx → Boot 기본 에러 필드 + Auth {@code code}/{@code message}.
     */
    @ExceptionHandler(AuthServerException.class)
    public ResponseEntity<Map<String, Object>> handleAuthServer(AuthServerException ex, HttpServletRequest request) {
        HttpStatusCode statusCode = ex.getStatus();
        int status = statusCode.value();
        HttpStatus resolved = HttpStatus.resolve(status);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now(ZoneOffset.UTC).toString());
        body.put("status", status);
        body.put("error", resolved != null ? resolved.getReasonPhrase() : "Error");
        body.put("path", request.getRequestURI());

        // Auth code·message 복사. 영문 실패는 화면 문구로 바꿈.
        if (StringUtils.hasText(ex.getResponseBody())) {
            try {
                JsonNode node = objectMapper.readTree(ex.getResponseBody());
                if (node.hasNonNull("code")) {
                    body.put("code", node.get("code").asText());
                }
                if (node.hasNonNull("message")) {
                    body.put("message", readableAuthMessage(node.get("message").asText()));
                }
                if (node.hasNonNull("code") && !body.containsKey("message")) {
                    body.put("message", authMessage(node.get("code").asText()));
                }

            } catch (Exception ignored) {
                body.put("message", ex.getResponseBody());
            }
        }

        if (!body.containsKey("message")) {
            body.put("message", "요청을 처리하지 못했습니다.");
        }

        return ResponseEntity.status(statusCode).body(body);
    }
}
