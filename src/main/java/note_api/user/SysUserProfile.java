package note_api.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

/** 프로필 그룹 순번만 수정. 다른 계정 칸은 조회·수정하지 않음. */
@Entity
@Table(name = "SYS_USER", schema = "note")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SysUserProfile {

    @Id
    @Column(name = "USER_SEQ", insertable = false, updatable = false)
    private Long userSeq;

    @Column(name = "USER_ID", nullable = false, length = 64, insertable = false, updatable = false)
    private String userId;

    @Column(name = "DEL_YN", nullable = false, length = 1, insertable = false, updatable = false)
    private String delYn;

    @Column(name = "PROFILE_FILE_GROUP_SEQ", insertable = false)
    private Long profileFileGroupSeq;

    /** 조회된 계정 순번과 프로필 그룹 순번. */
    SysUserProfile(Long userSeq, Long profileFileGroupSeq) {
        this.userSeq = userSeq;
        this.profileFileGroupSeq = profileFileGroupSeq;
    }

    /** 프로필 파일 그룹 순번 저장. */
    public void assignProfileFileGroup(long fileGroupSeq) {
        this.profileFileGroupSeq = fileGroupSeq;
    }
}
