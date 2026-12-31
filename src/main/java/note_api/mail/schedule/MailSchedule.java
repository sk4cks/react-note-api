package note_api.mail.schedule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import note_api.common.constants.DelYn;

import java.time.Instant;
import java.time.LocalDateTime;

/** 보내기 예약 한 건. 발송 시각은 절대 시점(timestamptz). */
@Entity
@Table(name = "MAIL_SCHEDULE", schema = "note")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "mail_schedule_seq")
    @SequenceGenerator(
            name = "mail_schedule_seq",
            sequenceName = "MAIL_SCHEDULE_SEQ",
            schema = "note",
            allocationSize = 1)
    @Column(name = "SCHEDULE_SEQ")
    private Long scheduleSeq;

    @Column(name = "USER_SEQ", nullable = false)
    private Long userSeq;

    @Column(name = "TO_EMAILS", nullable = false)
    private String toEmails;

    @Column(name = "CC_EMAILS", nullable = false)
    private String ccEmails;

    @Column(name = "BCC_EMAILS", nullable = false)
    private String bccEmails;

    @Column(name = "SUBJECT", nullable = false)
    private String subject;

    @Column(name = "BODY", nullable = false)
    private String body;

    @Column(name = "ATTACH_FILE_GROUP_SEQ")
    private Long attachFileGroupSeq;

    @Column(name = "SEND_AT", nullable = false)
    private Instant sendAt;

    @Column(name = "STATUS", nullable = false, length = 10)
    private String status;

    @Column(name = "SENT_AT")
    private Instant sentAt;

    @Column(name = "FAIL_REASON", length = 500)
    private String failReason;

    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "CREATED_BY")
    private Long createdBy;

    @Column(name = "UPDATED_BY")
    private Long updatedBy;

    @Column(name = "DEL_YN", nullable = false, length = 1)
    private String delYn;

    @Column(name = "DELETED_AT")
    private LocalDateTime deletedAt;

    /** 대기 상태 예약 행 생성. 주소는 쉼표로 이은 값. */
    public static MailSchedule create(
            Long userSeq,
            String toEmails,
            String ccEmails,
            String bccEmails,
            String subject,
            String body,
            Instant sendAt) {

        MailSchedule schedule = new MailSchedule();
        schedule.userSeq = userSeq;
        schedule.toEmails = toEmails;
        schedule.ccEmails = ccEmails;
        schedule.bccEmails = bccEmails;
        schedule.subject = subject;
        schedule.body = body;
        schedule.sendAt = sendAt;
        schedule.status = MailScheduleStatus.WAIT;
        schedule.createdBy = userSeq;
        schedule.updatedBy = userSeq;
        schedule.delYn = DelYn.N;

        return schedule;
    }

    /** 첨부 파일 그룹 연결. */
    public void assignAttachFileGroup(long fileGroupSeq) {
        this.attachFileGroupSeq = fileGroupSeq;
    }

    /** 예약 상태 변경. */
    public void changeStatus(String status) {
        this.status = status;
    }

    /** 발송 완료 표시. */
    public void markSent() {
        this.status = MailScheduleStatus.SENT;
        this.sentAt = Instant.now();
        this.failReason = null;
    }

    /** 발송 실패 표시. 사유는 500자까지. */
    public void markFailed(String reason) {
        this.status = MailScheduleStatus.FAILED;
        this.failReason = reason != null && reason.length() > 500 ? reason.substring(0, 500) : reason;
    }

    /** DEL_YN=Y. */
    public void softDelete(Long actorUserSeq) {
        if (DelYn.isDeleted(delYn)) {
            return;
        }

        this.delYn = DelYn.Y;
        this.deletedAt = LocalDateTime.now();
        this.updatedBy = actorUserSeq;
    }

    @PrePersist
    void onCreate() {

        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;

        if (this.delYn == null) {
            this.delYn = DelYn.N;
        }
    }

    @PreUpdate
    void onUpdate() {

        this.updatedAt = LocalDateTime.now();
    }
}
