package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TaskRepository extends JpaRepository<TeamTask, Long> {
    java.util.List<TeamTask> findByTeamIdOrderByDueDateAsc(Long teamId);
    java.util.Optional<TeamTask> findByIdAndTeamId(Long id, Long teamId);
    java.util.List<TeamTask> findByTeamIdAndAssigneeId(Long teamId, Long assigneeId);
    java.util.List<TeamTask> findByAssigneeIdOrderByDueDateAsc(Long assigneeId);
    void deleteByTeamId(Long teamId);
}
