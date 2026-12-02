package kr.ac.unilife.calendar;

import static org.assertj.core.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfficialCalendarProviderTest {
    private String fixture(String name) throws Exception {
        try (var stream = getClass().getResourceAsStream("/calendar-fixtures/" + name)) {
            if (stream == null) throw new IllegalArgumentException(name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    @Test void annualFetchCachesWholeAcademicYearsIncludingNextJanuaryAndFebruary() throws Exception {
        String prior = fixture("dongyang-year-2025.html"), current = fixture("dongyang-2026.html");
        var client = new OfficialSourceClient() {
            @Override public String fetchYear(UniversityCalendarProvider.SourceMetadata metadata,int year) {
                return switch(year) { case 2025 -> prior; case 2026 -> current; default -> throw new IllegalStateException("Unpublished year"); };
            }
        };
        var provider = new OfficialCalendarProvider(client,true);
        var school = new kr.ac.unilife.domain.University("dongyang-mirae-main",null,"동양미래대학교","본교","서울","https://www.dongyang.ac.kr","");
        var events = provider.fetchEvents(school,new UniversityCalendarProvider.Period(LocalDate.of(2026,1,1),LocalDate.of(2026,12,31)));
        assertThat(events).anySatisfy(e -> assertThat(e.startDate()).isEqualTo(LocalDate.of(2027,2,23)));
        assertThat(events).anySatisfy(e -> assertThat(e.startDate()).isEqualTo(LocalDate.of(2025,3,4)));
        assertThat(events).allSatisfy(e -> assertThat(e.externalKey()).matches("202[56]:[0-9a-f]{64}"));
    }
    @Test void dongyangRealAcademicYearUsesFullDatesAndCrossYearWinterBreak() throws Exception {
        var p = new OfficialCalendarProvider(new OfficialSourceClient(), true);
        var events = p.parseHtml(fixture("dongyang-2026.html"), 2026);
        assertThat(events).hasSize(126);
        assertThat(events).anySatisfy(e -> {
            assertThat(e.title()).isEqualTo("[2026학년도 1학기] 개강");
            assertThat(e.startDate()).isEqualTo(LocalDate.of(2026, 3, 3));
        });
        assertThat(events).anySatisfy(e -> {
            assertThat(e.startDate()).isEqualTo(LocalDate.of(2026,12,12));
            assertThat(e.endDate()).isEqualTo(LocalDate.of(2027,2,28));
        });
        assertThat(events).anySatisfy(e -> assertThat(e.startDate()).isEqualTo(LocalDate.of(2027,2,23)));
    }
    @Test void dongyangRejectsMissingPairsEmptyYearAndVisibleDateDrift() throws Exception {
        var p = new OfficialCalendarProvider(new OfficialSourceClient(), true);
        String html = fixture("dongyang-2026.html");
        assertThatThrownBy(() -> p.parseHtml(html.replaceFirst("jf_chk_cal_class\\('2026.03.01','2026.03.01'\\)", ""),2026)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> p.parseHtml(html.replaceFirst("03.01", "03.02"),2026)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> p.parseHtml("<input id=\"year\" value=\"2026\">",2026)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> p.parseHtml(html,2025)).isInstanceOf(IllegalStateException.class);
    }
    @Test void movedDateKeepsStableExternalKey() {
        var p = new OfficialCalendarProvider(new OfficialSourceClient(), true);
        String html = "<input id=\"year\" value=\"2026\"><div class=\"scheList\"><ul><li><dl><dt>03.01</dt><dd>개강</dd></dl></li></ul></div><script>jf_chk_cal_class('2026.03.01','2026.03.01')</script>";
        assertThat(p.parseHtml(html,2026).getFirst().externalKey()).isEqualTo(p.parseHtml(html.replace("03.01","03.02"),2026).getFirst().externalKey());
    }
    @Test void yonseiRealCalendarDeduplicatesOverlappingMonthListsAndInfersNextMonth() throws Exception {
        var p = new OfficialCalendarProvider(new OfficialSourceClient(), false);
        var events = p.parseHtml(fixture("yonsei-year-2026.html"),2026);
        assertThat(events).hasSize(86);
        assertThat(events.stream().filter(e -> e.title().equals("고난주간"))).singleElement().satisfies(e -> {
            assertThat(e.startDate()).isEqualTo(LocalDate.of(2026,3,30));
            assertThat(e.endDate()).isEqualTo(LocalDate.of(2026,4,4));
        });
        assertThat(events).anySatisfy(e -> {
            assertThat(e.title()).isEqualTo("2027-1학기 재입학 신청");
            assertThat(e.startDate()).isEqualTo(LocalDate.of(2026,11,23));
            assertThat(e.endDate()).isEqualTo(LocalDate.of(2026,12,4));
        });
    }
    @Test void namedRobotGroupOverridesWildcardAndSourceUrlsAreFixed() {
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nAllow: /\nUser-agent: UniversityLifeCalendar\nDisallow: /", "/calendar")).isFalse();
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nDisallow: /\nUser-agent: UniversityLifeCalendar\nAllow: /calendar", "/calendar")).isTrue();
        assertThatThrownBy(() -> OfficialSourceClient.requireAllowed(java.net.URI.create("https://127.0.0.1/calendar"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OfficialSourceClient.requireAllowed(java.net.URI.create("https://www.dongyang.ac.kr/other"))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void robotsHonorsExplicitProhibitionsAndAllowExceptions() {
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nAllow: /", "/calendar")).isTrue();
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nDisallow: /\nAllow: /calendar", "/calendar")).isTrue();
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nDisallow: /cal*", "/calendar")).isFalse();
        assertThat(OfficialSourceClient.robotsAllow("User-agent: *\nDisallow: /calendar$", "/calendar")).isFalse();
        assertThat(OfficialSourceClient.robotsAllow("<html>challenge</html>", "/calendar")).isFalse();
    }
}
