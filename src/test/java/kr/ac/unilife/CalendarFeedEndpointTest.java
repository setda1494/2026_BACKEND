package kr.ac.unilife;

import kr.ac.unilife.service.IntegratedCalendarService;
import kr.ac.unilife.web.CalendarController;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class CalendarFeedEndpointTest {
    @Test void authenticatedCalendarFeedRejectsInvalidOrExcessiveRanges() throws Exception {
        var service=mock(IntegratedCalendarService.class);
        var mvc=MockMvcBuilders.standaloneSetup(new CalendarController(service,Clock.systemUTC())).build();
        for(String[] range:new String[][]{{"2026-11-01","2026-11-01"},{"2026-11-31","2026-12-01"},{"2026-01-01","2027-01-01"},{"1899-12-31","1900-01-02"}})
            mvc.perform(get("/api/calendar/events").principal(()->"owner@example.com").param("start",range[0]).param("end",range[1])).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
