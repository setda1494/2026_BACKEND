package kr.ac.unilife.calendar;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AcademicChangeRepository extends JpaRepository<AcademicChange,Long> { List<AcademicChange> findTop100ByUniversityIdOrderByIdDesc(Long universityId); }
