package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CourseRepository extends JpaRepository<Course, Long> {
    java.util.List<Course> findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(Long ownerId);
    java.util.Optional<Course> findByIdAndOwnerId(Long id, Long ownerId);
}
