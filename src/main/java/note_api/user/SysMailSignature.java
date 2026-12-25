package note_api.user;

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

import java.time.LocalDateTime;

/** 계정 메일 서명 한 건. */
@Entity
@Table(name = "SYS_MAIL_SIGNATURE", schema = "note")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SysMailSignature {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sys_mail_signature_seq")
    @SequenceGenerator(
            name = "sys_mail_signature_seq",
            sequenceName = "MAIL_SIGNATURE_SEQ",
            schema = "note",
            allocationSize = 1)
    @Column(name = "SIGNATURE_SEQ")
    private Long signatureSeq;

    @Column(name = "USER_SEQ", nullable = false)
    private Long userSeq;

    @Column(name = "SIGNATURE_NAME", nullable = false, length = 40)
    private String signatureName;

    @Column(name = "SIGNATURE_BODY", nullable = false)
    private String signatureBody;

    @Column(name = "ACTIVE_YN", nullable = false, length = 1)
    private String activeYn;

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

    /** 서명 행 생성. */
    public static SysMailSignature create(Long userSeq, String name, String body, Long actorUserSeq) {

        SysMailSignature signature = new SysMailSignature();
        signature.userSeq = userSeq;
        signature.signatureName = name;
        signature.signatureBody = body;
        signature.createdBy = actorUserSeq;
        signature.updatedBy = actorUserSeq;
        signature.delYn = DelYn.N;
        signature.activeYn = DelYn.N;

        return signature;
    }

    /** 이름과 본문 수정. */
    public void update(String name, String body, Long actorUserSeq) {
        this.signatureName = name;
        this.signatureBody = body;
        this.updatedBy = actorUserSeq;
    }

    /** 사용할 서명인지 저장. */
    public void assignActive(boolean active, Long actorUserSeq) {
        this.activeYn = active ? DelYn.Y : DelYn.N;
        this.updatedBy = actorUserSeq;
    }

    /** ACTIVE_YN=Y면 사용 중. */
    public boolean isActive() {
        return DelYn.Y.equals(activeYn);
    }

    /** DEL_YN=Y. 사용 표시도 해제. */
    public void softDelete(Long actorUserSeq) {
        if (DelYn.isDeleted(delYn)) {
            return;
        }

        this.delYn = DelYn.Y;
        this.activeYn = DelYn.N;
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

        if (this.activeYn == null) {
            this.activeYn = DelYn.N;
        }
    }

    @PreUpdate
    void onUpdate() {

        this.updatedAt = LocalDateTime.now();
    }
}
