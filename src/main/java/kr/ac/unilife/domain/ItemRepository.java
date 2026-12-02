package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ItemRepository extends JpaRepository<WorkItem, Long> {
    java.util.List<WorkItem> findByOwnerIdOrderByDueAtAsc(Long ownerId);
    java.util.Optional<WorkItem> findByIdAndOwnerId(Long id, Long ownerId);
    java.util.List<WorkItem> findByCourseId(Long courseId);
}
