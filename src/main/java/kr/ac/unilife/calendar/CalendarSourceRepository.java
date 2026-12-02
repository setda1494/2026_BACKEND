package kr.ac.unilife.calendar;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface CalendarSourceRepository extends JpaRepository<UniversityCalendarSource,Long> {
 Optional<UniversityCalendarSource> findBySourceIdentifier(String identifier);
 Optional<UniversityCalendarSource> findByUniversityId(Long universityId);
 List<UniversityCalendarSource> findByEnabledTrue();
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from UniversityCalendarSource s join fetch s.university where s.id=:id") Optional<UniversityCalendarSource> lockById(@Param("id")Long id);
}
