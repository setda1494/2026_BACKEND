package kr.ac.unilife.holiday;

import org.junit.jupiter.api.Test;
import java.time.*;
import static org.mockito.Mockito.*;

class HolidaySyncLifecycleTest {
    @Test void optionalStartupAndDailySyncCurrentAndNextKoreanYear() {
        var service = mock(HolidayService.class);
        var lifecycle = new HolidaySyncLifecycle(service, true, false);
        lifecycle.ready(); verifyNoInteractions(service);
        lifecycle.daily();
        int year = LocalDate.now(ZoneId.of("Asia/Seoul")).getYear();
        verify(service).syncYear(year); verify(service).syncYear(year + 1);
        reset(service);
        new HolidaySyncLifecycle(service,true,true).ready();
        verify(service).syncYear(year); verify(service).syncYear(year + 1);
        reset(service);
        new HolidaySyncLifecycle(service,false,true).ready();
        new HolidaySyncLifecycle(service,false,true).daily();
        verifyNoInteractions(service);
    }
}
