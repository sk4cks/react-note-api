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

    /** ApiException의 status와 code·localeCode·message를 ErrorResponse로 반환. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getErrorCode().getStatus())
                .body(ErrorResponse.from(ex));
    }

    /** 필드 검증 실패를 칸별 localeCode로 모아 400 응답. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        String localeCode = "VALIDATION_FAILED";

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            String fieldLocale = fieldError.getDefaultMessage();
            errors.putIfAbsent(fieldError.getField(), fieldLocale);

            if ("VALIDATION_FAILED".equals(localeCode)) {
                localeCode = fieldLocale;
            }
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ValidationErrorResponse("VALIDATION_FAILED", localeCode, localeCode, errors));
    }

    /**
     * Auth Server 4xx/5xx → Boot 기본 에러 필드 + Auth {@code code}/{@code localeCode}/{@code message}.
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

        // Auth code·localeCode·message 복사.
        if (StringUtils.hasText(ex.getResponseBody())) {
            try {
                JsonNode node = objectMapper.readTree(ex.getResponseBody());
                if (node.hasNonNull("code")) {
                    body.put("code", node.get("code").asText());
                }
                if (node.hasNonNull("localeCode")) {
                    body.put("localeCode", node.get("localeCode").asText());
                }
                if (node.hasNonNull("localeArgs") && node.get("localeArgs").isObject()) {
                    body.put("localeArgs", objectMapper.convertValue(node.get("localeArgs"), Map.class));
                }
                if (node.hasNonNull("message")) {
                    body.put("message", node.get("message").asText());
                }
                if (node.hasNonNull("code") && !body.containsKey("localeCode")) {
                    body.put("localeCode", node.get("code").asText());
                }
                if (node.hasNonNull("errors") && node.get("errors").isObject()) {
                    body.put("errors", objectMapper.convertValue(node.get("errors"), Map.class));
                }

            } catch (Exception ignored) {
                body.put("message", ex.getResponseBody());
            }
        }

        if (!body.containsKey("localeCode")) {
            body.put("localeCode", "REQUEST_FAILED");
        }

        if (!body.containsKey("message")) {
            body.put("message", body.get("localeCode"));
        }

        return ResponseEntity.status(statusCode).body(body);
    }
}
