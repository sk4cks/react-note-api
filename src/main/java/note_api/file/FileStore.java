package note_api.file;

import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 파일 바이트 저장. 경로는 파일 루트 기준 상대 경로. */
@Component
public class FileStore {

    private static final Logger log = LoggerFactory.getLogger(FileStore.class);

    private final Path fileDir;

    /** 파일 루트 준비. */
    public FileStore(@Value("${app.file-dir:${user.home}/files}") String fileDir) {
        this.fileDir = Path.of(fileDir).toAbsolutePath().normalize();
    }

    /** 상대 경로에 파일 저장. */
    public void write(String relativePath, byte[] bytes) {

        try {
            Path path = file(relativePath);
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);

        } catch (IOException ex) {
            log.error("File write failed: {}", relativePath, ex);
            throw new ApiException(ErrorCode.FILE_STORE, "파일 저장에 실패했습니다");
        }
    }

    /** 없으면 null. 상대 경로 파일 조회. */
    public byte[] read(String relativePath) {

        Path path = file(relativePath);

        if (!Files.isRegularFile(path)) {
            return null;
        }

        try {
            return Files.readAllBytes(path);

        } catch (IOException ex) {
            log.error("File read failed: {}", relativePath, ex);
            throw new ApiException(ErrorCode.FILE_STORE, "파일 조회에 실패했습니다");
        }
    }

    /** 상대 경로 파일 삭제. */
    public void delete(String relativePath) {

        try {
            Files.deleteIfExists(file(relativePath));

        } catch (IOException ex) {
            log.error("File delete failed: {}", relativePath, ex);
            throw new ApiException(ErrorCode.FILE_STORE, "파일 삭제에 실패했습니다");
        }
    }

    /** 파일 루트 안의 파일만 반환. 경로 이탈이면 예외. */
    private Path file(String relativePath) {

        Path path = fileDir.resolve(relativePath).normalize();

        if (!path.startsWith(fileDir)) {
            throw new ApiException(ErrorCode.FILE_INVALID);
        }

        return path;
    }
}
