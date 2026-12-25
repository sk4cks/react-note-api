package note_api.user;

/** 프로필 사진 저장 요청. image가 있으면 저장, removeImage면 삭제. */
public record ProfileImageSaveRequest(
        String image,
        String originName,
        boolean removeImage
) {}
