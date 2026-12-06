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

/** 파일 한 건. 경로는 파일 루트 기준 상대 경로. */
@Entity
@Table(name = "SYS_FILE", schema = "note")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SysFile {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sys_file_seq")
    @SequenceGenerator(
            name = "sys_file_seq",
            sequenceName = "FILE_SEQ",
            schema = "note",
            allocationSize = 1)
    @Column(name = "FILE_SEQ")
    private Long fileSeq;

    @Column(name = "FILE_GROUP_SEQ", nullable = false)
    private Long fileGroupSeq;

    @Column(name = "FILE_PATH", nullable = false, length = 500)
    private String filePath;

    @Column(name = "ORIGIN_NAME", length = 255)
    private String originName;

    @Column(name = "CONTENT_TYPE", nullable = false, length = 100)
    private String contentType;

    @Column(name = "FILE_SIZE", nullable = false)
    private Long fileSize;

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

    /** 그룹에 파일 행 생성. */
    public static SysFile create(
            Long fileGroupSeq,
            String filePath,
            String originName,
            String contentType,
            long fileSize,
            Long actorUserSeq) {
        SysFile file = new SysFile();
        file.fileGroupSeq = fileGroupSeq;
        file.filePath = filePath;
        file.originName = originName;
        file.contentType = contentType;
        file.fileSize = fileSize;
        file.createdBy = actorUserSeq;
        file.updatedBy = actorUserSeq;
        file.delYn = DelYn.N;

        return file;
    }

    /** 같은 행의 경로·이름·종류·크기 변경. */
    public void replace(String filePath, String originName, String contentType, long fileSize, Long actorUserSeq) {
        this.filePath = filePath;
        this.originName = originName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.updatedBy = actorUserSeq;
    }

    /** DEL_YN=Y. 그룹 순번은 유지. */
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
