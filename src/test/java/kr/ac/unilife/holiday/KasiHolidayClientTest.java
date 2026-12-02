package kr.ac.unilife.holiday;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class KasiHolidayClientTest {
    private final KasiHolidayClient client = new KasiHolidayClient(new ObjectMapper(), "fixture-key");
    private byte[] fixture(String name) throws Exception {
        try (var stream = getClass().getResourceAsStream("/holiday-fixtures/" + name)) { return stream.readAllBytes(); }
    }
    @Test void parsesOfficialXmlAndJsonFormats() throws Exception {
        var xml = client.parse(fixture("rest.xml"), 2026, KasiHolidayClient.Kind.REST, 1);
        var json = client.parse(fixture("anniversary.json"), 2026, KasiHolidayClient.Kind.ANNIVERSARY, 1);
        assertThat(xml.items()).singleElement().satisfies(i -> { assertThat(i.title()).isEqualTo("삼일절"); assertThat(i.holiday()).isTrue(); });
        assertThat(json.items()).singleElement().satisfies(i -> { assertThat(i.title()).isEqualTo("납세자의 날"); assertThat(i.holiday()).isFalse(); });
    }
    @Test void rejectsXxeErrorsWrongYearsOversizeAndIncompleteMetadata() throws Exception {
        String xml = new String(fixture("rest.xml"), StandardCharsets.UTF_8);
        for (String invalid : List.of(xml.replace("20260301", "20250301"), xml.replace("<resultCode>00", "<resultCode>30"),
                xml.replace("<isHoliday>Y", "<isHoliday>maybe"), xml.replace("<totalCount>1</totalCount>", ""),
                xml.replace("<response>", "<!DOCTYPE response [<!ENTITY xxe SYSTEM 'file:///etc/passwd'>]><response>"),
                xml.replace("<locdate>20260301", "<locdate>20260230"))) {
            assertThatThrownBy(() -> client.parse(invalid.getBytes(StandardCharsets.UTF_8), 2026, KasiHolidayClient.Kind.REST, 1))
                    .isInstanceOf(KasiHolidayClient.HolidayFetchException.class).hasMessage("특일정보 응답 검증 실패");
        }
        assertThatThrownBy(() -> client.parse(new byte[1_048_577], 2026, KasiHolidayClient.Kind.REST, 1)).isInstanceOf(KasiHolidayClient.HolidayFetchException.class);
    }
    @Test void fetchesAllThreeKindsAndRejectsPartialPagination() {
        var calls = new ArrayList<String>();
        var stub = new KasiHolidayClient(new ObjectMapper(), "fixture-key") {
            @Override byte[] request(Kind kind, int year, int page) {
                calls.add(kind.operation());
                return ("{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":\"\",\"numOfRows\":100,\"pageNo\":1,\"totalCount\":0}}}").getBytes(StandardCharsets.UTF_8);
            }
        };
        assertThat(stub.fetchYear(2026)).isEmpty();
        assertThat(calls).containsExactly("getRestDeInfo", "getHoliDeInfo", "getAnniversaryInfo");
        var partial = new KasiHolidayClient(new ObjectMapper(), "fixture-key") {
            @Override byte[] request(Kind kind, int year, int page) {
                return ("{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":\"\",\"numOfRows\":100,\"pageNo\":1,\"totalCount\":2}}}").getBytes(StandardCharsets.UTF_8);
            }
        };
        assertThatThrownBy(() -> partial.fetchYear(2026)).isInstanceOf(KasiHolidayClient.HolidayFetchException.class);
    }
    @Test void collectsEveryPageAndRejectsChangingYearTotals() {
        var pages = new ArrayList<Integer>();
        var stub = new KasiHolidayClient(new ObjectMapper(), "fixture-key") {
            @Override byte[] request(Kind kind, int year, int page) {
                pages.add(page);
                String items = java.util.stream.IntStream.range(0, page == 1 ? 100 : 1)
                        .mapToObj(index -> "{\"dateName\":\"fixture-"+((page-1)*100+index)+"\",\"locdate\":20260101,\"isHoliday\":\"Y\"}")
                        .collect(java.util.stream.Collectors.joining(","));
                return ("{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":{\"item\":["+items+"]},\"numOfRows\":100,\"pageNo\":"+page+",\"totalCount\":101}}}").getBytes(StandardCharsets.UTF_8);
            }
        };
        assertThat(stub.fetchYear(2026)).hasSize(303);
        assertThat(pages).containsExactly(1,2,1,2,1,2);
        var changed = new KasiHolidayClient(new ObjectMapper(), "fixture-key") {
            @Override byte[] request(Kind kind, int year, int page) {
                byte[] valid = stub.request(kind,year,page);
                return new String(valid,StandardCharsets.UTF_8).replace("\"totalCount\":101", "\"totalCount\":"+(page == 1 ? 101 : 102)).getBytes(StandardCharsets.UTF_8);
            }
        };
        assertThatThrownBy(() -> changed.fetchYear(2026)).isInstanceOf(KasiHolidayClient.HolidayFetchException.class);
    }
    @Test void rejectsSameKindDuplicateIdentityWithinAndAcrossPages() {
        for (boolean acrossPages : List.of(false, true)) {
            var duplicate = new KasiHolidayClient(new ObjectMapper(), "fixture-key") {
                @Override byte[] request(Kind kind, int year, int page) {
                    int count = acrossPages ? (page == 1 ? 100 : 1) : 2;
                    String items = java.util.stream.IntStream.range(0,count)
                            .mapToObj(index -> "{\"dateName\":\"fixture-"+(acrossPages && page == 1 ? index : 0)+"\",\"locdate\":20260101,\"isHoliday\":\"Y\"}")
                            .collect(java.util.stream.Collectors.joining(","));
                    return ("{\"response\":{\"header\":{\"resultCode\":\"00\"},\"body\":{\"items\":{\"item\":["+items+"]},\"numOfRows\":100,\"pageNo\":"+page+",\"totalCount\":"+(acrossPages?101:2)+"}}}").getBytes(StandardCharsets.UTF_8);
                }
            };
            assertThatThrownBy(() -> duplicate.fetchYear(2026)).isInstanceOf(KasiHolidayClient.HolidayFetchException.class);
        }
    }
    @Test void noKeyCanNeverConstructRequestAndErrorsContainNoSecret() {
        var empty = new KasiHolidayClient(new ObjectMapper(), "");
        assertThat(empty.configured()).isFalse();
        assertThatThrownBy(() -> empty.fetchYear(2026)).isInstanceOf(KasiHolidayClient.HolidayFetchException.class)
                .hasNoCause().hasMessageNotContaining("serviceKey");
    }
}
