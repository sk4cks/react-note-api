package note_api.file.domain;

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

/** 파일 묶음. 모듈은 이 순번만 가진다. */
@Entity
@Table(name = "SYS_FILE_GROUP", schema = "note")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SysFileGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sys_file_group_seq")
    @SequenceGenerator(
            name = "sys_file_group_seq",
            sequenceName = "FILE_GROUP_SEQ",
            schema = "note",
            allocationSize = 1)
    @Column(name = "FILE_GROUP_SEQ")
    private Long fileGroupSeq;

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

    /** 파일 그룹 생성. */
    public static SysFileGroup create(Long actorUserSeq) {
        SysFileGroup group = new SysFileGroup();
        group.createdBy = actorUserSeq;
        group.updatedBy = actorUserSeq;
        group.delYn = DelYn.N;

        return group;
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
