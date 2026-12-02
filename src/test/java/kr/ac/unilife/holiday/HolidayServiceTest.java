package kr.ac.unilife.holiday;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class HolidayServiceTest {
    final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    final HolidayYearCacheRepository repository = mock(HolidayYearCacheRepository.class);
    final HolidayCacheWriter writer = mock(HolidayCacheWriter.class);
    final KasiHolidayClient client = mock(KasiHolidayClient.class);
    HolidayService service(boolean mock) { return new HolidayService(repository, writer, client, mapper, mock); }
    @Test void noKeyIsBlockedAndQueriesNeverFetchOrWrite() {
        var service = service(false);
        assertThat(service.status()).containsEntry("status", "BLOCKED").containsEntry("mock", false);
        assertThat(service.events(LocalDate.of(2026,1,1), LocalDate.of(2026,12,31))).isEmpty();
        service.syncYear(2026);
        verify(client, never()).fetchYear(anyInt()); verifyNoInteractions(writer);
    }
    @Test void combinesDuplicateDateAndTitleButRetainsDifferentTitles() {
        when(client.configured()).thenReturn(true);
        LocalDate day = LocalDate.of(2026,3,1);
        when(client.fetchYear(2026)).thenReturn(List.of(new KasiHolidayClient.Item("삼일절", day, true, "공휴일"),
                new KasiHolidayClient.Item("삼일절", day, false, "국경일"), new KasiHolidayClient.Item("다른 기념일", day, false, "기념일")));
        var service = service(false);
        service.syncYear(2026);
        var captor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(writer).replace(eq(2026), eq("KASI"), captor.capture());
        assertThat(captor.getValue()).contains("공휴일, 국경일", "다른 기념일");
        assertThat(service.status()).containsEntry("status", "VERIFIED");
    }
    @Test void failureNeverReplacesOldYearAndReadsCachedOfficialData() throws Exception {
        when(client.configured()).thenReturn(true);
        var view = new HolidayService.HolidayView("kasi:2026:1", "보존된 공휴일", LocalDate.of(2026,1,1), true, "공휴일", false);
        var cache = new HolidayYearCache(2026, "KASI", mapper.writeValueAsString(List.of(view)));
        when(repository.findBySourceAndCacheYearBetween("KASI",2026,2026)).thenReturn(List.of(cache));
        when(repository.existsBySource("KASI")).thenReturn(true);
        when(client.fetchYear(2026)).thenThrow(new KasiHolidayClient.HolidayFetchException());
        var service = service(false); service.syncYear(2026);
        assertThat(service.events(LocalDate.of(2026,1,1),LocalDate.of(2026,2,1))).containsExactly(view);
        assertThat(service.status()).containsEntry("status", "IMPLEMENTED").containsEntry("stale", true).containsEntry("available", true);
        verifyNoInteractions(writer);
    }
    @Test void explicitMockUsesSeparateSourceAndLabelsEveryEvent() {
        var service = service(true); service.syncYear(2026);
        verify(writer).replace(eq(2026), eq("MOCK"), contains("[예시]"));
        assertThat(service.status()).containsEntry("status", "MOCK").containsEntry("mock", true);
        verifyNoInteractions(client);
        service.events(LocalDate.of(2026,1,1),LocalDate.of(2026,1,2));
        verify(repository).findBySourceAndCacheYearBetween("MOCK",2026,2026);
    }
    @Test void incorrectlyTaggedMockCannotAppearAsOfficial() throws Exception {
        var mockView = new HolidayService.HolidayView("mock-holiday:2026:1", "예시",LocalDate.of(2026,1,1),true,"예시",true);
        when(repository.findBySourceAndCacheYearBetween("KASI",2026,2026))
                .thenReturn(List.of(new HolidayYearCache(2026,"KASI",mapper.writeValueAsString(List.of(mockView)))));
        assertThat(service(false).events(LocalDate.of(2026,1,1),LocalDate.of(2026,1,2))).isEmpty();
    }
    @Test void yearAndDateRangeBoundariesAreValidated() {
        var service = service(false);
        assertThatThrownBy(() -> service.syncYear(2101)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.events(LocalDate.of(2026,2,1),LocalDate.of(2026,1,1))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(writer, client);
    }
    @Test void duplicatedProviderRowsCannotReplacePreviouslyGoodCache() throws Exception {
        var old = new HolidayService.HolidayView("kasi:previous", "기존 정상 일정", LocalDate.of(2026,1,1), true,"공휴일",false);
        when(repository.findBySourceAndCacheYearBetween("KASI",2026,2026))
                .thenReturn(List.of(new HolidayYearCache(2026,"KASI",mapper.writeValueAsString(List.of(old)))));
        var duplicateClient = new KasiHolidayClient(mapper,"fixture-key") {
            @Override byte[] request(Kind kind,int year,int page) {
                String item = "{\"dateName\":\"중복 응답\",\"locdate\":20260101,\"isHoliday\":\"Y\"}";
                return ("{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":{\"item\":["+item+","+item+"]},\"numOfRows\":100,\"pageNo\":1,\"totalCount\":2}}}")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
            }
        };
        var service = new HolidayService(repository,writer,duplicateClient,mapper,false);
        service.syncYear(2026);
        verifyNoInteractions(writer);
        assertThat(service.events(LocalDate.of(2026,1,1),LocalDate.of(2026,1,2))).containsExactly(old);
        assertThat(service.status()).containsEntry("stale",true).containsEntry("status","IMPLEMENTED");
    }
}
