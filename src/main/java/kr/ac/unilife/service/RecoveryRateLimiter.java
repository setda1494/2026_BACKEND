package kr.ac.unilife.service;

import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class RecoveryRateLimiter {
    private record Window(Instant start,int count) {}
    private final Map<String,Window> windows=new HashMap<>();
    private final Clock clock;
    private final int limit;
    public RecoveryRateLimiter(Clock clock,@Value("${app.recovery.rate-limit:20}") int limit) { this.clock=clock; this.limit=Math.max(1,limit); }
    public void check(String key) { check(key,limit); }
    public synchronized void check(String key,int maximum) {
        Instant now=clock.instant(); windows.entrySet().removeIf(e -> !e.getValue().start().plusSeconds(900).isAfter(now));
        Window previous=windows.get(key);
        if(previous==null&&windows.size()>=10000) throw limited();
        if(previous!=null&&previous.count()>=maximum) throw limited();
        windows.put(key,new Window(previous==null?now:previous.start(),previous==null?1:previous.count()+1));
    }
    private ResponseStatusException limited() { return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"복구 요청이 많습니다. 15분 후 다시 시도해 주세요."); }
}
