package note_api.user;

/** 비밀번호 변경 요청. */
public record AccountPasswordSaveRequest(
        String currentPassword,
        String newPassword
) {}
