package note_api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SocialCompleteRequest(
        @NotBlank(message = "USER_ID_REQUIRED")
        @Size(min = 3, max = 64, message = "USER_ID_LENGTH")
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "USER_ID_PATTERN")
                String userId) {}
