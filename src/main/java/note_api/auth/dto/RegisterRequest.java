package note_api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import note_api.common.PasswordRules;

public record RegisterRequest(
        @NotBlank(message = "USER_ID_REQUIRED")
        @Size(min = 3, max = 64, message = "USER_ID_LENGTH")
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "USER_ID_PATTERN")
                String userId,
        @NotBlank(message = "ACCOUNT_PASSWORD_REQUIRED")
        @Pattern(regexp = PasswordRules.PATTERN, message = PasswordRules.LOCALE_CODE)
                String password) {}
