package kr.ac.unilife.holiday;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HolidayYearCacheRepository extends JpaRepository<HolidayYearCache, String> {
    List<HolidayYearCache> findBySourceAndCacheYearBetween(String source, int fromYear, int toYear);
    boolean existsBySource(String source);
}
