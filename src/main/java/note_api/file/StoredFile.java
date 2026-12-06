package note_api.file;

import note_api.file.domain.SysFile;

/** 파일 행. 경로는 파일 루트 기준. */
public record StoredFile(
        Long fileSeq,
        Long fileGroupSeq,
        String filePath,
        String originName,
        String contentType,
        long fileSize
) {

    /** 엔티티로 응답 생성. */
    public static StoredFile from(SysFile file) {
        return new StoredFile(
                file.getFileSeq(),
                file.getFileGroupSeq(),
                file.getFilePath(),
                file.getOriginName(),
                file.getContentType(),
                file.getFileSize());
    }
}
