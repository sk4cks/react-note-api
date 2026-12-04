package note_api.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 로컬 비밀번호 변경 요청. */
public record PasswordChangeRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 4, max = 100) String newPassword
) {}
