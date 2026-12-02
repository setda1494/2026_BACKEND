package kr.ac.unilife.calendar;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;
import org.springframework.beans.factory.annotation.Value;
@Configuration @EnableScheduling
public class CalendarSyncLifecycle {
 private final CalendarSyncService sync; private final boolean enabled,onStartup;
 public CalendarSyncLifecycle(CalendarSyncService sync,@Value("${app.calendar.sync-enabled:false}")boolean enabled,@Value("${app.calendar.sync-on-startup:false}")boolean onStartup){this.sync=sync;this.enabled=enabled;this.onStartup=onStartup;}
 @EventListener(ApplicationReadyEvent.class) public void ready(){sync.initializeSources();if(onStartup)sync.syncAll();}
 @Scheduled(cron="0 0 4 * * *",zone="Asia/Seoul") public void daily(){if(enabled)sync.syncAll();}
}
