package kr.ac.unilife;
import java.time.*;
import kr.ac.unilife.service.RecoveryRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
class RecoveryRateLimiterTest {
    @Test void publicRecoveryIsLimitedPerKeyAndWindowExpires() {
        class Time extends Clock {
            Instant now=Instant.parse("2026-11-08T00:00:00Z");
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return this; }
            public Instant instant() { return now; }
        }
        Time time=new Time(); var limiter=new RecoveryRateLimiter(time,2);
        limiter.check("client-a"); limiter.check("client-a");
        assertThatThrownBy(() -> limiter.check("client-a")).isInstanceOfSatisfying(ResponseStatusException.class,e -> assertThat(e.getStatusCode().value()).isEqualTo(429));
        assertThatCode(() -> limiter.check("client-b")).doesNotThrowAnyException();
        time.now=time.now.plusSeconds(900);
        assertThatCode(() -> limiter.check("client-a")).doesNotThrowAnyException();
    }
}
