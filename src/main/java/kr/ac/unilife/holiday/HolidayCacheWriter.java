package kr.ac.unilife.holiday;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;

@Service
public class HolidayCacheWriter {
    private final HolidayYearCacheRepository repository;
    public HolidayCacheWriter(HolidayYearCacheRepository repository) { this.repository = repository; }
    @Transactional
    public void replace(int year, String source, String eventsJson) {
        if (year < 1900 || year > 2100 || !Set.of("KASI", "MOCK").contains(source)) throw new IllegalArgumentException("Invalid holiday cache scope");
        repository.saveAndFlush(new HolidayYearCache(year, source, eventsJson));
    }
}
