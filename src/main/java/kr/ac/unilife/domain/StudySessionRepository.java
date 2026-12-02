package kr.ac.unilife.domain;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StudySessionRepository extends JpaRepository<StudySession,Long> {
 List<StudySession> findByOwnerIdOrderByStartsAtAsc(Long ownerId);
 Optional<StudySession> findByIdAndOwnerId(Long id,Long ownerId);
 List<StudySession> findByItemId(Long itemId);
}
