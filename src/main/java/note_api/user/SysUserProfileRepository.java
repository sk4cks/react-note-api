package note_api.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysUserProfileRepository extends JpaRepository<SysUserProfile, Long> {

    /** 탈퇴하지 않은 계정 조회. */
    Optional<SysUserProfile> findByUserIdAndDelYn(String userId, String delYn);
}
