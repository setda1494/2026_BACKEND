package kr.ac.unilife.weather;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import kr.ac.unilife.service.AccountService;
import org.springframework.stereotype.Service;

@Service
public class WeatherService {
    private static final ZoneId SEOUL=ZoneId.of("Asia/Seoul");
    private final AccountService accounts;
    private final WeatherClient client;
    private final Clock clock;
    private final Map<String,Snapshot> cache=new ConcurrentHashMap<>();
    private record Snapshot(JsonNode data, Instant updatedAt, Instant attemptedAt, boolean failed) {}
    public WeatherService(AccountService accounts,WeatherClient client,Clock clock) { this.accounts=accounts; this.client=client; this.clock=clock; }
    public Map<String,Object> view(String email) {
        var school=accounts.current(email).getUniversity();
        var region=WeatherRegion.find(school==null?null:school.getRegion());
        Map<String,Object> view=new LinkedHashMap<>();
        view.put("configured",region.isPresent()); view.put("available",false); view.put("stale",false);
        view.put("locationLabel",region.map(WeatherRegion::label).orElse("학교 지역 미설정"));
        view.put("sourceName","Open-Meteo 예보"); view.put("sourceUrl","https://open-meteo.com/");
        view.put("updatedAt",""); view.put("error",school==null?"설정에서 학교를 선택하면 학교 지역의 날씨를 볼 수 있어요.":"이 학교의 지역은 날씨 조회를 지원하지 않아요.");
        view.put("hasError",true); view.put("hasUpdatedAt",false);
        view.put("today",Map.of()); view.put("days",List.of());
        if(region.isEmpty()) return view;
        WeatherRegion point=region.get(); Instant now=clock.instant();
        Snapshot snapshot=cache.compute(point.name(),(key,old) -> {
            if(old!=null && now.isBefore(old.attemptedAt.plus(Duration.ofMinutes(30)))) return old;
            try {
                JsonNode data=client.fetch(point);
                if(data==null || !"Asia/Seoul".equals(data.path("timezone").asText()) || !data.path("daily").path("time").isArray()) throw new IllegalArgumentException("Invalid forecast");
                boolean useful=false;
                LocalDate date=LocalDate.ofInstant(now,SEOUL);
                for(int i=0;i<data.path("daily").path("time").size();i++) {
                    String day=data.path("daily").path("time").path(i).asText();
                    if(day.compareTo(date.toString())>=0 && day.compareTo(date.plusDays(6).toString())<=0 &&
                        (number(data.path("daily").path("temperature_2m_max").path(i)) || number(data.path("daily").path("temperature_2m_min").path(i)) || number(data.path("daily").path("weather_code").path(i)))) useful=true;
                }
                if(!useful) throw new IllegalArgumentException("Empty forecast");
                return new Snapshot(data,now,now,false);
            } catch(Exception e) { return new Snapshot(old==null?null:old.data,old==null?null:old.updatedAt,now,true); }
        });
        view.put("hasError",snapshot.failed); view.put("hasUpdatedAt",snapshot.updatedAt!=null);
        view.put("error",snapshot.failed?"날씨를 새로 가져오지 못했어요. 잠시 후 다시 확인해 주세요.":"");
        view.put("stale",snapshot.failed && snapshot.data!=null);
        if(snapshot.data==null) return view;
        view.put("updatedAt",DateTimeFormatter.ofPattern("M/d HH:mm").withZone(SEOUL).format(snapshot.updatedAt)+" KST");
        LocalDate today=LocalDate.ofInstant(now,SEOUL);
        JsonNode daily=snapshot.data.path("daily"); List<Map<String,Object>> days=new ArrayList<>();
        boolean available=false;
        for(int n=0;n<7;n++) {
            LocalDate day=today.plusDays(n); int index=-1;
            for(int i=0;i<daily.path("time").size();i++) if(day.toString().equals(daily.path("time").path(i).asText())) { index=i; break; }
            JsonNode high=daily.path("temperature_2m_max").path(index),low=daily.path("temperature_2m_min").path(index),rain=daily.path("precipitation_probability_max").path(index),code=daily.path("weather_code").path(index);
            Map<String,Object> row=new LinkedHashMap<>();
            row.put("date",day.toString()); row.put("label",n==0?"오늘":day.format(DateTimeFormatter.ofPattern("M/d (E)",Locale.KOREAN)));
            row.put("high",value(high,"°")); row.put("low",value(low,"°")); row.put("rain",value(rain,"%")); row.put("summary",summary(code));
            row.put("current",n==0 && day.toString().equals(snapshot.data.path("current").path("time").asText().split("T")[0])?value(snapshot.data.path("current").path("temperature_2m"),"°"):"—");
            row.put("hasData",number(high)||number(low)||number(code));
            available|=Boolean.TRUE.equals(row.get("hasData")); days.add(row);
        }
        view.put("available",available); view.put("today",days.getFirst()); view.put("days",days);
        return view;
    }
    private static boolean number(JsonNode value) { return value.isNumber() && Double.isFinite(value.asDouble()); }
    private static String value(JsonNode value,String unit) { return number(value)?String.format(Locale.ROOT,"%.0f",value.asDouble())+unit:"—"; }
    private static String summary(JsonNode code) {
        if(!number(code)) return "정보 없음";
        return switch(code.asInt()) {
            case 0 -> "맑음"; case 1,2 -> "구름 조금"; case 3 -> "흐림"; case 45,48 -> "안개";
            case 51,53,55,56,57 -> "이슬비"; case 61,63,65,66,67,80,81,82 -> "비";
            case 71,73,75,77,85,86 -> "눈"; case 95,96,99 -> "뇌우"; default -> "정보 없음";
        };
    }
}
