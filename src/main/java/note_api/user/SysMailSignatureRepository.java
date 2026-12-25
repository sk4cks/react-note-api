package note_api.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 계정 메일 서명 조회. */
public interface SysMailSignatureRepository extends JpaRepository<SysMailSignature, Long> {

    /** 계정의 삭제되지 않은 서명. 순번 오름차순. */
    List<SysMailSignature> findByUserSeqAndDelYnOrderBySignatureSeqAsc(Long userSeq, String delYn);
}
