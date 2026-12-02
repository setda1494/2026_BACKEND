package kr.ac.unilife.holiday;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = {"app.calendar.sync-enabled=false", "app.calendar.sync-on-startup=false", "app.holidays.sync-enabled=false"})
@Import(HolidayCacheWriter.class)
class HolidayCacheWriterTest {
    @Autowired HolidayCacheWriter writer;
    @Autowired HolidayYearCacheRepository repository;
    @Test void replacesAnnualSnapshotWithoutOverwritingOtherSourceOrYear() {
        writer.replace(2026,"KASI","old"); writer.replace(2026,"MOCK","mock"); writer.replace(2027,"KASI","next");
        writer.replace(2026,"KASI","new");
        assertThat(repository.findBySourceAndCacheYearBetween("KASI",2026,2026)).singleElement()
                .extracting(HolidayYearCache::getEventsJson).isEqualTo("new");
        assertThat(repository.findById("MOCK:2026")).get().extracting(HolidayYearCache::getEventsJson).isEqualTo("mock");
        assertThat(repository.findById("KASI:2027")).get().extracting(HolidayYearCache::getEventsJson).isEqualTo("next");
        assertThat(repository.count()).isEqualTo(3);
    }
}
