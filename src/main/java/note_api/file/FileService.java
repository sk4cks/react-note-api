package note_api.file;

import lombok.RequiredArgsConstructor;
import note_api.common.constants.DelYn;
import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import note_api.file.domain.SysFile;
import note_api.file.domain.SysFileGroup;
import note_api.file.repository.SysFileGroupRepository;
import note_api.file.repository.SysFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** 파일 그룹·파일 행 저장. 파일 바이트는 {@link FileStore}. */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final Pattern FILE_PATH = Pattern.compile("^[A-Za-z0-9_-]+(/[A-Za-z0-9_.-]+)*$");
    private static final int MAX_BYTES = 20_000_000;

    private final SysFileGroupRepository sysFileGroupRepository;
    private final SysFileRepository sysFileRepository;

    /** 파일 그룹 생성. */
    @Transactional
    public long createGroup(Long actorUserSeq) {

        SysFileGroup group = sysFileGroupRepository.save(SysFileGroup.create(actorUserSeq));

        return group.getFileGroupSeq();
    }

    /** 그룹의 활성 파일 목록 조회. */
    @Transactional(readOnly = true)
    public List<StoredFile> list(Long fileGroupSeq) {

        requireGroup(fileGroupSeq);

        return sysFileRepository.findByFileGroupSeqAndDelYnOrderByFileSeqAsc(fileGroupSeq, DelYn.N).stream()
                .map(StoredFile::from)
                .toList();
    }

    /** 그룹의 마지막 활성 파일 조회. 없으면 빈 값. */
    @Transactional(readOnly = true)
    public Optional<StoredFile> findActive(Long fileGroupSeq) {

        requireGroup(fileGroupSeq);

        return sysFileRepository.findFirstByFileGroupSeqAndDelYnOrderByFileSeqDesc(fileGroupSeq, DelYn.N)
                .map(StoredFile::from);
    }

    /** 그룹에 파일 행 추가. */
    @Transactional
    public StoredFile add(
            Long fileGroupSeq, String filePath, String originName, String contentType, long fileSize, Long actorUserSeq) {

        requireGroup(fileGroupSeq);
        String path = checkedPath(filePath, fileSize);
        SysFile file = sysFileRepository.save(SysFile.create(
                fileGroupSeq, path, originName(originName, path), contentType.trim(), fileSize, actorUserSeq));

        return StoredFile.from(file);
    }

    /** 마지막 활성 파일 행 교체. 없으면 추가. 이전 경로 반환. 그룹 순번은 유지. */
    @Transactional
    public String replaceActive(
            Long fileGroupSeq, String filePath, String originName, String contentType, long fileSize, Long actorUserSeq) {

        requireGroup(fileGroupSeq);
        String path = checkedPath(filePath, fileSize);
        String name = originName(originName, path);
        Optional<SysFile> current = sysFileRepository
                .findFirstByFileGroupSeqAndDelYnOrderByFileSeqDesc(fileGroupSeq, DelYn.N);
        String previousPath = current.map(SysFile::getFilePath).orElse("");

        if (current.isPresent()) {
            current.get().replace(path, name, contentType.trim(), fileSize, actorUserSeq);
            sysFileRepository.save(current.get());

        } else {
            sysFileRepository.save(SysFile.create(
                    fileGroupSeq, path, name, contentType.trim(), fileSize, actorUserSeq));
        }

        if (path.equals(previousPath)) {
            return "";
        }

        return previousPath;
    }

    /** 마지막 활성 파일 행 삭제. 그룹 순번은 유지. */
    @Transactional
    public void deleteActive(Long fileGroupSeq, Long actorUserSeq) {

        requireGroup(fileGroupSeq);
        Optional<SysFile> current = sysFileRepository
                .findFirstByFileGroupSeqAndDelYnOrderByFileSeqDesc(fileGroupSeq, DelYn.N);

        if (current.isEmpty()) {
            return;
        }

        current.get().softDelete(actorUserSeq);
        sysFileRepository.save(current.get());
    }

    /** 파일 순번으로 파일 행 삭제. */
    @Transactional
    public void delete(Long fileSeq, Long actorUserSeq) {

        SysFile file = sysFileRepository.findById(fileSeq)
                .orElseThrow(() -> new ApiException(ErrorCode.FILE_NOT_FOUND));
        file.softDelete(actorUserSeq);
        sysFileRepository.save(file);
    }

    private void requireGroup(Long fileGroupSeq) {

        if (fileGroupSeq == null || !sysFileGroupRepository.existsById(fileGroupSeq)) {
            throw new ApiException(ErrorCode.FILE_GROUP_NOT_FOUND);
        }
    }

    private String checkedPath(String filePath, long fileSize) {

        String path = filePath == null ? "" : filePath.trim();

        if (path.contains("..") || !FILE_PATH.matcher(path).matches() || fileSize <= 0 || fileSize > MAX_BYTES) {
            throw new ApiException(ErrorCode.FILE_INVALID);
        }

        return path;
    }

    private String originName(String originName, String filePath) {

        String name = originName == null ? "" : originName.trim().replace("\\", "").replace("/", "");

        if (!StringUtils.hasText(name)) {
            return filePath.substring(filePath.lastIndexOf('/') + 1);
        }

        if (name.length() > 255) {
            return name.substring(0, 255);
        }

        return name;
    }
}
