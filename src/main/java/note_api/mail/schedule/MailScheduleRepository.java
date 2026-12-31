package note_api.mail.schedule;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 보내기 예약 조회. */
public interface MailScheduleRepository extends JpaRepository<MailSchedule, Long> {

    /** 계정의 예약편지함 목록. 발송 시각 오름차순. */
    List<MailSchedule> findByUserSeqAndDelYnAndStatusInOrderBySendAtAsc(
            Long userSeq, String delYn, Collection<String> statuses);

    /** 계정의 예약 한 건. */
    Optional<MailSchedule> findByScheduleSeqAndUserSeqAndDelYn(Long scheduleSeq, Long userSeq, String delYn);

    /** 예약편지함 건수. */
    long countByUserSeqAndDelYnAndStatusIn(Long userSeq, String delYn, Collection<String> statuses);

    /** 발송 시각이 지난 대기 건. 발송 시각 오름차순 50건. */
    List<MailSchedule> findTop50ByStatusAndDelYnAndSendAtLessThanEqualOrderBySendAtAsc(
            String status, String delYn, Instant now);

    /** 상태 변경 전에 잠그는 예약 한 건. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MailSchedule> findByScheduleSeqAndDelYn(Long scheduleSeq, String delYn);

    /** 상태별 예약 잠금 조회. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<MailSchedule> findByStatusAndDelYn(String status, String delYn);
}
