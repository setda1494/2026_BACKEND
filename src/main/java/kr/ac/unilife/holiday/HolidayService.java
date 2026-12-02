package kr.ac.unilife.holiday;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class HolidayService {
    public record HolidayView(String key, String title, LocalDate date, boolean isHoliday, String kinds, boolean mock) {}
    private final HolidayYearCacheRepository repository;
    private final HolidayCacheWriter writer;
    private final KasiHolidayClient client;
    private final ObjectMapper mapper;
    private final boolean mockEnabled;
    private final Map<Integer, String> attempts = new ConcurrentHashMap<>();
    public HolidayService(HolidayYearCacheRepository repository, HolidayCacheWriter writer, KasiHolidayClient client,
                          ObjectMapper mapper, @Value("${app.holidays.mock-enabled:${HOLIDAYS_MOCK_ENABLED:false}}") boolean mockEnabled) {
        this.repository = repository; this.writer = writer; this.client = client; this.mapper = mapper; this.mockEnabled = mockEnabled;
    }
    /** Inclusive range, database only. UI requests never trigger synchronization. */
    public List<HolidayView> events(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from) || from.getYear() < 1900 || to.getYear() > 2100) throw new IllegalArgumentException("Invalid holiday date range");
        var result = new ArrayList<HolidayView>();
        for (HolidayYearCache cache : repository.findBySourceAndCacheYearBetween(source(), from.getYear(), to.getYear())) {
            try {
                List<HolidayView> items = mapper.readValue(cache.getEventsJson(), new TypeReference<>() {});
                // Defense in depth: an incorrect source tag must never expose mock as official.
                if (items.stream().anyMatch(item -> item.mock() != mockEnabled || item.date().getYear() != cache.getCacheYear())) {
                    attempts.put(cache.getCacheYear(), "DEGRADED"); continue;
                }
                for (HolidayView item : items) if (!item.date().isBefore(from) && !item.date().isAfter(to)) result.add(item);
            } catch (Exception ignored) { attempts.put(cache.getCacheYear(), "DEGRADED"); }
        }
        result.sort(Comparator.comparing(HolidayView::date).thenComparing(HolidayView::title));
        return List.copyOf(result);
    }
    /** Remote collection completes before the short, separate cache transaction. */
    public synchronized void syncYear(int year) {
        if (year < 1900 || year > 2100) throw new IllegalArgumentException("Invalid holiday year");
        if (!mockEnabled && !client.configured()) { attempts.put(year, "BLOCKED"); return; }
        try {
            List<HolidayView> events = mockEnabled ? mockEvents(year) : merge(client.fetchYear(year));
            String json = mapper.writeValueAsString(events);
            writer.replace(year, source(), json);
            attempts.put(year, mockEnabled ? "MOCK" : "VERIFIED");
            org.slf4j.LoggerFactory.getLogger(getClass()).info("Holiday cache sync succeeded: source={}, year={}, entries={}",source(),year,events.size());
        } catch (Exception ignored) {
            // Provider exceptions can contain credentials. Only a fixed public status escapes.
            attempts.put(year, "DEGRADED");
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Holiday cache sync failed: source={}, year={}",source(),year);
        }
    }
    public Map<String, Object> status() {
        boolean available = repository.existsBySource(source());
        String status;
        if (mockEnabled) status = "MOCK";
        else if (!client.configured()) status = "BLOCKED";
        else if (attempts.containsValue("DEGRADED")) status = "IMPLEMENTED";
        else if (attempts.containsValue("VERIFIED")) status = "VERIFIED";
        else status = "IMPLEMENTED";
        String label = switch (status) {
            case "MOCK" -> "예시 특일정보 · 실제 공식 공휴일이 아닙니다";
            case "BLOCKED" -> "공식 특일정보 인증키 미설정" + (available ? " · 저장된 캐시 표시" : " · 공식 일정 미제공");
            case "VERIFIED" -> "한국천문연구원 특일정보 · 공식 연동";
            default -> "특일정보 첫 동기화 대기" + (available ? " · 저장된 캐시 표시" : "");
        };
        boolean stale = attempts.containsValue("DEGRADED");
        if (stale && !mockEnabled) label = "특일정보 갱신 실패" + (available ? " · 이전 캐시 유지" : " · 공식 일정 미제공");
        return Map.of("status", status, "label", label, "mock", mockEnabled, "available", available,
                "stale", stale, "lastError", stale ? "특일정보 동기화 또는 캐시 검증 실패" : "", "years", new TreeMap<>(attempts));
    }
    private String source() { return mockEnabled ? "MOCK" : "KASI"; }
    private List<HolidayView> merge(List<KasiHolidayClient.Item> items) {
        var combined = new LinkedHashMap<String, HolidayView>();
        for (var item : items) {
            String stable = UUID.nameUUIDFromBytes((item.date() + "\n" + item.title()).getBytes(StandardCharsets.UTF_8)).toString();
            String key = "kasi:" + stable;
            HolidayView prior = combined.get(key);
            var kinds = new LinkedHashSet<String>();
            if (prior != null) kinds.addAll(Arrays.asList(prior.kinds().split(", ")));
            kinds.add(item.kind());
            combined.put(key, new HolidayView(key, item.title(), item.date(), item.holiday() || prior != null && prior.isHoliday(), String.join(", ", kinds), false));
        }
        return List.copyOf(combined.values());
    }
    private List<HolidayView> mockEvents(int year) {
        return List.of(new HolidayView("mock-holiday:" + year + ":new-year", "[예시] 새해", LocalDate.of(year,1,1), true, "예시", true),
                new HolidayView("mock-holiday:" + year + ":anniversary", "[예시] 기념일", LocalDate.of(year,3,3), false, "예시", true));
    }
}
