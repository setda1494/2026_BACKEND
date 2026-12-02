package kr.ac.unilife.weather;

import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.AccountService;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeatherTest {
    final ObjectMapper mapper=new ObjectMapper();
    final AccountService accounts=mock(AccountService.class);
    final WeatherClient client=mock(WeatherClient.class);
    final MutableClock clock=new MutableClock(Instant.parse("2026-11-09T15:01:00Z"));
    final WeatherService service=new WeatherService(accounts,client,clock);
    @BeforeEach void users() {
        when(accounts.current("seoul")).thenReturn(user("서울특별시"));
        when(accounts.current("busan")).thenReturn(user("부산광역시"));
        when(accounts.current("other-seoul")).thenReturn(user("서울"));
        when(accounts.current("none")).thenReturn(new AppUser());
        when(accounts.current("unknown")).thenReturn(user("알 수 없는 지역"));
    }
    @Test void rendersSevenDaysUsingSeoulDateAndCachesByRegion() throws Exception {
        when(client.fetch(any())).thenReturn(fixture());
        var result=service.view("seoul");
        assertThat(result).containsEntry("available",true).containsEntry("stale",false).containsEntry("locationLabel","서울 · 대표지역 서울");
        assertThat(days(result)).hasSize(7);
        assertThat(days(result).getFirst()).containsEntry("date","2026-11-10").containsEntry("high","15°").containsEntry("rain","20%").containsEntry("summary","맑음").containsEntry("current","11°");
        assertThat(result.get("updatedAt")).isEqualTo("11/10 00:01 KST");
        service.view("other-seoul");
        verify(client,times(1)).fetch(any());
    }
    @Test void preservesMissingFieldsRatherThanInventingZero() throws Exception {
        var data=fixture(); ((com.fasterxml.jackson.databind.node.ObjectNode)data.path("daily")).putNull("precipitation_probability_max");
        ((com.fasterxml.jackson.databind.node.ArrayNode)data.path("daily").path("temperature_2m_min")).set(0,mapper.nullNode());
        ((com.fasterxml.jackson.databind.node.ArrayNode)data.path("daily").path("weather_code")).set(1,mapper.nullNode());
        when(client.fetch(any())).thenReturn(data);
        var result=service.view("seoul");
        assertThat(days(result).getFirst()).containsEntry("low","—").containsEntry("rain","—");
        assertThat(days(result).get(1)).containsEntry("summary","정보 없음");
    }
    @Test void retainsLastGoodForecastAndBacksOffFailures() throws Exception {
        when(client.fetch(any())).thenReturn(fixture()).thenThrow(new java.io.IOException("offline"));
        service.view("seoul"); clock.now=clock.now.plusSeconds(1801);
        var failed=service.view("seoul");
        assertThat(failed).containsEntry("available",true).containsEntry("stale",true).containsEntry("updatedAt","11/10 00:01 KST");
        assertThat((String)failed.get("error")).isNotEmpty();
        service.view("seoul"); verify(client,times(2)).fetch(any());
    }
    @Test void initialFailureIsUnavailableAndSeparateRegionsNeverLeakForecasts() throws Exception {
        when(client.fetch(argThat(r -> r!=null && r.name().equals("서울")))).thenReturn(fixture());
        when(client.fetch(argThat(r -> r!=null && r.name().equals("부산")))).thenThrow(new java.io.IOException());
        service.view("seoul"); var result=service.view("busan");
        assertThat(result).containsEntry("available",false).containsEntry("stale",false).containsEntry("locationLabel","부산 · 대표지역 부산");
        assertThat(days(result)).isEmpty();
        service.view("busan"); verify(client,times(2)).fetch(any());
    }
    @Test void unconfiguredAndUnsupportedSchoolsDoNotUseNetwork() {
        assertThat(service.view("none")).containsEntry("configured",false);
        assertThat(service.view("unknown")).containsEntry("configured",false);
        verifyNoInteractions(client);
    }
    @Test void rejectsWrongTimezoneAndEmptyForecastWithoutReplacingLastGood() throws Exception {
        var wrong=fixture(); ((com.fasterxml.jackson.databind.node.ObjectNode)wrong).put("timezone","UTC");
        when(client.fetch(any())).thenReturn(fixture(),wrong);
        service.view("seoul"); clock.now=clock.now.plusSeconds(1801);
        assertThat(service.view("seoul")).containsEntry("available",true).containsEntry("stale",true);
    }
    @Test void mapsAllSeventeenProvinceNamesAndAliases() {
        for(String region:List.of("서울특별시","부산광역시","대구광역시","인천광역시","광주광역시","대전광역시","울산광역시","세종특별자치시","경기도","강원특별자치도","충청북도","충청남도","전북특별자치도","전라남도","경상북도","경상남도","제주특별자치도"))
            assertThat(WeatherRegion.find(region)).as(region).isPresent();
        assertThat(WeatherRegion.find("경기")).isEqualTo(WeatherRegion.find("경기도"));
        assertThat(WeatherRegion.find("https://example.com")).isEmpty();
    }
    @SuppressWarnings("unchecked") List<Map<String,Object>> days(Map<String,Object> view) { return (List<Map<String,Object>>)view.get("days"); }
    AppUser user(String region) { AppUser user=new AppUser(); user.setUniversity(new University("test-"+region,null,"검증대학교","본교",region,"https://example.com",null)); return user; }
    JsonNode fixture() throws Exception {
        return mapper.readTree("""
            {"timezone":"Asia/Seoul","current":{"time":"2026-11-10T00:00","temperature_2m":11,"weather_code":0},
             "daily":{"time":["2026-11-10","2026-11-11","2026-11-12","2026-11-13","2026-11-14","2026-11-15","2026-11-16"],
              "temperature_2m_max":[15,16,17,18,19,20,21],"temperature_2m_min":[5,6,7,8,9,10,11],
              "weather_code":[0,3,61,71,95,2,45],"precipitation_probability_max":[20,30,40,50,60,70,80]}}
            """);
    }
    static class MutableClock extends Clock {
        Instant now; MutableClock(Instant now) { this.now=now; }
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
}
