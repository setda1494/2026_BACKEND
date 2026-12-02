package kr.ac.unilife.calendar;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CalendarSyncRunRepository extends JpaRepository<CalendarSyncRun,Long> { java.util.List<CalendarSyncRun> findTop20ByOrderByIdDesc(); }
