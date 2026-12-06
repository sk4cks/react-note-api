package note_api.file.repository;

import note_api.file.domain.SysFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SysFileRepository extends JpaRepository<SysFile, Long> {

    /** 그룹의 활성 파일. 순번 오름차순. */
    List<SysFile> findByFileGroupSeqAndDelYnOrderByFileSeqAsc(Long fileGroupSeq, String delYn);

    /** 그룹의 활성 파일. 여러 건이면 마지막 순번. */
    Optional<SysFile> findFirstByFileGroupSeqAndDelYnOrderByFileSeqDesc(Long fileGroupSeq, String delYn);
}
