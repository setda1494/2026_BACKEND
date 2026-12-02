package kr.ac.unilife.calendar;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.*;
import java.util.*;
public interface AcademicEventRepository extends JpaRepository<AcademicEvent,Long> {
 Optional<AcademicEvent> findBySourceIdAndExternalKey(Long sourceId,String externalKey);
 @Query("select e from AcademicEvent e where e.university.id=:university and e.startDate<=:to and e.endDate>=:from order by e.startDate,e.title") List<AcademicEvent> inPeriod(@Param("university")Long university,@Param("from")LocalDate from,@Param("to")LocalDate to);
 List<AcademicEvent> findBySourceId(Long sourceId);
 long countByUniversityId(Long universityId);
}
