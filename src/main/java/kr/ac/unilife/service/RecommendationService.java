package kr.ac.unilife.service;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecommendationService {
    private final PlannerService planner;
    private final OllamaClient ollama;
    private final Clock clock;
    private final int cooldown;
    private final Semaphore generating=new Semaphore(1);
    private final Map<String,Instant> recent=new ConcurrentHashMap<>();
    public RecommendationService(PlannerService planner,OllamaClient ollama,Clock clock,@Value("${app.ai.cooldown-seconds:30}") int cooldown) {
        this.planner=planner; this.ollama=ollama; this.clock=clock; this.cooldown=Math.max(0,cooldown);
    }
    public List<Map<String,Object>> inputs(String email) {
        return planner.items(email,null).stream().filter(i -> !Boolean.TRUE.equals(i.get("done"))).limit(15)
            .map(i -> Views.map("id",i.get("id"),"title",i.get("title"),"kind",i.get("kind"),"dueAt",i.get("dueAt"),"priority",i.get("priority"))).toList();
    }
    public Map<String,Object> generate(String email) {
        var items=inputs(email);
        if(items.isEmpty()) return Views.map("empty",true);
        if(!generating.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"다른 추천을 생성 중입니다. 잠시 후 다시 시도해 주세요.");
        try {
            Instant now=clock.instant(); Instant last=recent.get(email);
            if(last!=null&&last.plusSeconds(cooldown).isAfter(now)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"추천은 30초 간격으로 생성할 수 있어요.");
            recent.entrySet().removeIf(e -> e.getValue().plusSeconds(Math.max(30,cooldown)).isBefore(now));
            recent.put(email,now);
            return ollama.generate(items,LocalDateTime.now(clock).toString());
        } finally { generating.release(); }
    }
}
