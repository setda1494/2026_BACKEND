package kr.ac.unilife.holiday;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;
import java.time.*;

@Configuration
@EnableScheduling
public class HolidaySyncLifecycle {
    private final HolidayService service;
    private final boolean enabled, startup;
    public HolidaySyncLifecycle(HolidayService service,
            @Value("${app.holidays.sync-enabled:${HOLIDAYS_SYNC_ENABLED:true}}") boolean enabled,
            @Value("${app.holidays.sync-on-startup:${HOLIDAYS_SYNC_ON_STARTUP:false}}") boolean startup) {
        this.service = service; this.enabled = enabled; this.startup = startup;
    }
    @EventListener(ApplicationReadyEvent.class)
    public void ready() { if (enabled && startup) syncCurrentAndNextYear(); }
    @Scheduled(cron = "0 15 4 * * *", zone = "Asia/Seoul")
    public void daily() { if (enabled) syncCurrentAndNextYear(); }
    private void syncCurrentAndNextYear() {
        int year = LocalDate.now(ZoneId.of("Asia/Seoul")).getYear();
        service.syncYear(year); service.syncYear(year + 1);
    }
}
