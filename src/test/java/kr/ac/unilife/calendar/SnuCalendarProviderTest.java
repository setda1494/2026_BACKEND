package kr.ac.unilife.calendar;
import java.time.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class SnuCalendarProviderTest {
 String fixture(String name)throws Exception{try(var s=getClass().getResourceAsStream("/calendar-fixtures/"+name)){return new String(s.readAllBytes(),StandardCharsets.UTF_8);}}
 @Test void officialYearHasFullRangesAndFollowingJanuaryFebruary()throws Exception{
  var provider=new SnuCalendarProvider(new OfficialSourceClient());var events=provider.parseHtml(fixture("snu-2026.html"),2026);assertThat(events).hasSize(58);
  assertThat(events).anySatisfy(e->{assertThat(e.title()).isEqualTo("2027학년도 제1학기 복학(귀) 신청");assertThat(e.startDate()).isEqualTo(LocalDate.of(2026,12,15));assertThat(e.endDate()).isEqualTo(LocalDate.of(2027,2,26));});
  assertThat(events).anySatisfy(e->{assertThat(e.title()).isEqualTo("2027학년도 제1학기 수강신청");assertThat(e.startDate()).isEqualTo(LocalDate.of(2027,1,26));assertThat(e.endDate()).isEqualTo(LocalDate.of(2027,2,2));});
  assertThat(events).anySatisfy(e->{assertThat(e.title()).isEqualTo("2027학년도 제1학기 교내 및 발전재단 장학금 신청");assertThat(e.startDate()).isEqualTo(LocalDate.of(2026,11,23));assertThat(e.endDate()).isEqualTo(LocalDate.of(2026,12,11));});
  assertThat(events).allSatisfy(e->{assertThat(e.externalKey()).startsWith("2026:");assertThat(e.sourceUrl()).isEqualTo("https://www.snu.ac.kr/academics/resources/calendar");});
 }
 @Test void previousAcademicYearIsIndependentAndDateMovementKeepsIdentity()throws Exception{
  var p=new SnuCalendarProvider(new OfficialSourceClient());assertThat(p.parseHtml(fixture("snu-2025.html"),2025)).hasSize(60);String html=fixture("snu-2026.html");var before=p.parseHtml(html,2026).stream().filter(e->e.title().equals("제1학기 개강")).findFirst().orElseThrow();var after=p.parseHtml(html.replaceFirst("03\\(화\\)","04(수)"),2026).stream().filter(e->e.title().equals("제1학기 개강")).findFirst().orElseThrow();assertThat(after.externalKey()).isEqualTo(before.externalKey());assertThat(after.startDate()).isEqualTo(before.startDate().plusDays(1));
 }
 @Test void unknownYearMissingMonthsOrChangedRowsFailClosed()throws Exception{
  var p=new SnuCalendarProvider(new OfficialSourceClient());String h=fixture("snu-2026.html");assertThatThrownBy(()->p.parseHtml(h,2027)).isInstanceOf(IllegalStateException.class);assertThatThrownBy(()->p.parseHtml(h.replaceFirst("month-text","broken-month"),2026)).isInstanceOf(IllegalStateException.class);assertThatThrownBy(()->p.parseHtml(h.replaceFirst("class=\"day\"","class=\"changed-day\""),2026)).isInstanceOf(IllegalStateException.class);assertThatThrownBy(()->p.parseHtml("<h3>2026학년도</h3>",2026)).isInstanceOf(IllegalStateException.class);
 }
 @Test void silentlyChangedMonthRowClassesCannotProducePartialSuccess()throws Exception {
  var p=new SnuCalendarProvider(new OfficialSourceClient());String h=fixture("snu-2026.html");int from=h.indexOf("<span class=\"month-text\">4월</span>"),to=h.indexOf("<span class=\"month-text\">5월</span>");String changed=h.substring(0,from)+h.substring(from,to).replace("class=\"work\"","class=\"work-new\"")+h.substring(to);assertThatThrownBy(()->p.parseHtml(changed,2026)).isInstanceOf(IllegalStateException.class);
 }
 @Test void sourcePolicyAllowsThisCollectorAndSourceQueryIsRestricted()throws Exception{
  assertThat(OfficialSourceClient.robotsAllow(fixture("snu-robots.txt"),"/academics/resources/calendar")).isTrue();
  assertThatCode(()->OfficialSourceClient.requireAllowed(java.net.URI.create("https://www.snu.ac.kr/academics/resources/calendar?year=2026"))).doesNotThrowAnyException();
  assertThatThrownBy(()->OfficialSourceClient.requireAllowed(java.net.URI.create("https://www.snu.ac.kr/academics/resources/calendar?year=2026&redirect=https://127.0.0.1"))).isInstanceOf(IllegalArgumentException.class);
 }
}
