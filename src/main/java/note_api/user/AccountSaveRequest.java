package note_api.user;

/** 계정 저장 요청. 빈 사진·비밀번호는 유지. removeImage면 사진 삭제. */
public record AccountSaveRequest(
        String image,
        String originName,
        String currentPassword,
        String newPassword,
        boolean removeImage
) {}
