package kr.ac.unilife.calendar;

import static org.assertj.core.api.Assertions.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class KoreaCalendarProviderTest {
    private String fixture(int semester) throws Exception {return fixture(2026,semester);}
    private String fixture(int year,int semester) throws Exception {
        try(var input=getClass().getResourceAsStream("/calendar-fixtures/korea-registrar-"+year+"-"+semester+".html")) {
            return new String(input.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    @Test void selectsCategoryFromOfficialYearOptionsRatherThanAssumingCurrentId() throws Exception {
        assertThat(KoreaCalendarProvider.categoryFor(fixture(1),2026,1)).isEqualTo("1668");
        assertThat(KoreaCalendarProvider.categoryFor(fixture(1),2025,2)).isEqualTo("1613");
        assertThatThrownBy(()->KoreaCalendarProvider.categoryFor(fixture(1),2027,1)).isInstanceOf(IllegalStateException.class);
    }
    @Test void realSemestersPreserveRangesAndNextYearFebruaryWithoutAugustDuplicates() throws Exception {
        var provider=new KoreaCalendarProvider(new OfficialSourceClient());
        var events=provider.parseYear(fixture(1),fixture(2),2026);
        assertThat(events).hasSize(70);
        assertThat(events).anySatisfy(e->{
            assertThat(e.title()).isEqualTo("휴·복학 신청");
            assertThat(e.startDate()).isEqualTo(LocalDate.of(2027,2,1));
            assertThat(e.endDate()).isEqualTo(LocalDate.of(2027,2,25));
        });
        assertThat(events.stream().filter(e->e.title().equals("광복절(공휴일)"))).hasSize(1);
        assertThat(events).allSatisfy(e->{assertThat(e.externalKey()).matches("2026:[0-9a-f]{64}");assertThat(e.startDate()).isAfterOrEqualTo(LocalDate.of(2026,3,1));});
    }
    @Test void annualFetchUsesPublishedYearSelectorAndCachesCompleteDisjointCohorts() throws Exception {
        var source=new OfficialSourceClient(){
            @Override public String fetchPage(UniversityCalendarProvider.SourceMetadata metadata,URI uri)throws Exception {
                if(uri.getQuery()==null)return fixture(1);
                var query=uri.getQuery();
                int year=query.contains("cYear=2025")?2025:2026;
                int term=query.contains("hakGi=1")?1:2;
                assertThat(query).contains("srCategoryId1="+(year==2025?"1613":"1668"));
                return fixture(year,term);
            }
        };
        var provider=new KoreaCalendarProvider(source);
        var school=new kr.ac.unilife.domain.University("korea-seoul",null,"고려대학교","서울","서울","https://www.korea.ac.kr","");
        var events=provider.fetchEvents(school,new UniversityCalendarProvider.Period(LocalDate.of(2026,1,1),LocalDate.of(2026,12,31)));
        assertThat(events).anySatisfy(e->assertThat(e.startDate()).isEqualTo(LocalDate.of(2027,2,26)));
        assertThat(events).anySatisfy(e->assertThat(e.externalKey()).startsWith("2025:"));
        assertThat(events.stream().filter(e->e.title().equals("휴·복학 신청")&&e.startDate().equals(LocalDate.of(2026,2,2)))).hasSize(1);
    }
    @Test void changedColumnsMonthCarryEmptyOrWrongSelectionFailClosed() throws Exception {
        var provider=new KoreaCalendarProvider(new OfficialSourceClient());
        String first=fixture(1),second=fixture(2);
        assertThatThrownBy(()->provider.parseYear(first.replaceFirst("dateInfo","changed"),second,2026)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(()->provider.parseYear(first.replaceFirst("month2","month9"),second,2026)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(()->provider.parseYear(first,second,2025)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(()->provider.parseYear("<html></html>",second,2026)).isInstanceOf(IllegalStateException.class);
    }
    @Test void sharedClientAllowsOnlyFixedNumericCalendarQueries() {
        assertThatCode(()->OfficialSourceClient.requireAllowed(URI.create("https://registrar.korea.ac.kr/eduinfo/affairs/schedule.do?cYear=2026&hakGi=2&srCategoryId1=1668"))).doesNotThrowAnyException();
        assertThatCode(()->OfficialSourceClient.requireAllowed(URI.create("https://www.snu.ac.kr/academics/resources/calendar?year=2026"))).doesNotThrowAnyException();
        assertThatThrownBy(()->OfficialSourceClient.requireAllowed(URI.create("https://www.snu.ac.kr/academics/resources/calendar?year=2026&url=http://localhost"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->OfficialSourceClient.requireAllowed(URI.create("https://registrar.korea.ac.kr/eduinfo/affairs/schedule.do?cYear=1999&hakGi=2&srCategoryId1=1668"))).isInstanceOf(IllegalArgumentException.class);
    }
}
