package note_api.file.repository;

import note_api.file.domain.SysFileGroup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SysFileGroupRepository extends JpaRepository<SysFileGroup, Long> {
}
