package kr.ac.unilife.calendar;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.context.annotation.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:calendar-sync;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.calendar.cooldown-seconds=60"})
class CalendarSyncTest {
 @TestConfiguration static class Config {
  @Bean FakeProvider fakeProvider(){return new FakeProvider();}
  @Bean @Primary MutableClock calendarClock(){return new MutableClock();}
 }
 static class MutableClock extends Clock {
  Instant value=Instant.parse("2026-12-28T00:00:00Z"); public ZoneId getZone(){return ZoneId.of("Asia/Seoul");} public Clock withZone(ZoneId z){return this;} public Instant instant(){return value;} void next(){value=value.plusSeconds(61);}
 }
 static class FakeProvider implements UniversityCalendarProvider {
  List<Event> values=List.of(); boolean fail,valid=true;AtomicInteger calls=new AtomicInteger();CountDownLatch entered,release;
  public boolean supports(University u){return u.getCatalogKey().equals("sync-test");}
  public boolean validateSource(){return valid;}
  public SourceMetadata getSourceMetadata(){return new SourceMetadata("test-source","sync-test","TEST",URI.create("https://calendar.example/official"),URI.create("https://calendar.example/data"),URI.create("https://calendar.example/robots.txt"),Instant.EPOCH,"fixture only");}
  public List<Event> fetchEvents(University u,Period p)throws Exception{calls.incrementAndGet();if(entered!=null){entered.countDown();if(!release.await(5,TimeUnit.SECONDS))throw new IllegalStateException("test timeout");}if(fail)throw new IllegalStateException("fixture failure");return values;}
 }
 @Autowired CalendarSyncService sync;@Autowired FakeProvider provider;@Autowired MutableClock clock;@Autowired CalendarSourceRepository sources;@Autowired AcademicEventRepository events;@Autowired CalendarSyncRunRepository runs;@Autowired UniversityRepository universities;@Autowired AccountService accounts;@Autowired AcademicCalendarService academic;
 @Autowired AcademicChangeRepository changes;@Autowired AcademicChangeService changeService;
 University school;Long sourceId;
 final UniversityCalendarProvider.Period period=new UniversityCalendarProvider.Period(LocalDate.of(2026,1,1),LocalDate.of(2027,12,31));
 @BeforeEach void prepare(){changes.deleteAll();events.deleteAll();runs.deleteAll();sources.deleteAll();school=universities.findByCatalogKey("sync-test").orElseGet(()->universities.save(new University("sync-test",null,"검증 대학","본교","서울","https://calendar.example","https://calendar.example/official")));provider.values=List.of(event("winter","겨울 방학","2026-12-30","2027-01-02"));provider.fail=false;provider.valid=true;provider.calls.set(0);provider.entered=null;provider.release=null;sync.initializeSources();sourceId=sources.findBySourceIdentifier("test-source").orElseThrow().id;clock.next();}
 static UniversityCalendarProvider.Event event(String key,String title,String start,String end){return new UniversityCalendarProvider.Event(key,title,"공식 fixture",LocalDate.parse(start),LocalDate.parse(end),null,null,true,"ACADEMIC","https://calendar.example/official");}
 @Test void cachesSameSchoolAndUpdatesMovedDatesWithoutDuplicates(){assertThat(sync.sync(sourceId,period).created()).isEqualTo(1);assertThat(sync.sync(sourceId,period).status()).startsWith("SKIPPED");assertThat(provider.calls.get()).isEqualTo(1);clock.next();assertThat(sync.sync(sourceId,period).created()).isZero();assertThat(events.countByUniversityId(school.getId())).isEqualTo(1);clock.next();provider.values=List.of(event("winter","겨울 방학","2026-12-31","2027-01-04"));assertThat(sync.sync(sourceId,period).updated()).isEqualTo(1);assertThat(events.findAll().getFirst().getEndDate()).isEqualTo(LocalDate.of(2027,1,4));assertThat(events.findAll().getFirst().updatedAt).isEqualTo(clock.instant());}
 @Test void emptyOrFailedFetchPreservesLastGoodEvents(){sync.sync(sourceId,period);Instant good=sources.findById(sourceId).orElseThrow().lastSuccessfulSyncAt;clock.next();provider.values=List.of();assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.count()).isEqualTo(1);assertThat(sources.findById(sourceId).orElseThrow().lastSuccessfulSyncAt).isEqualTo(good);clock.next();provider.fail=true;assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.count()).isEqualTo(1);assertThat(universities.findById(school.getId()).orElseThrow().getCalendarSupportStatus()).isEqualTo("DEGRADED");}
 @Test void malformedDuplicatesRollBackAndRecordFailure(){sync.sync(sourceId,period);clock.next();provider.values=List.of(event("duplicate","변경","2026-12-30","2027-01-02"),event("duplicate","다른 내용","2026-12-31","2027-01-03"));assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.findAll()).hasSize(1);assertThat(events.findAll().getFirst().title).isEqualTo("겨울 방학");assertThat(runs.findAll()).anySatisfy(r->assertThat(r.getStatus()).isEqualTo("FAILED"));}
 @Test void universityScopeAndSharedCacheAreIndependentOfUser(){sync.sync(sourceId,period);var another=universities.findByCatalogKey("korea-seoul").orElseThrow();String a=UUID.randomUUID()+"@example.com",b=UUID.randomUUID()+"@example.com";accounts.register(new Forms.Register(a,"SafeCalendarPass42!","가",school.getId()));accounts.register(new Forms.Register(b,"SafeCalendarPass42!","나",school.getId()));assertThat((List<?>)academic.schoolSummary(a,LocalDate.of(2027,1,1),LocalDate.of(2027,1,31)).get("events")).hasSize(1);assertThat((List<?>)academic.schoolSummary(b,LocalDate.of(2027,1,1),LocalDate.of(2027,1,31)).get("events")).hasSize(1);accounts.updateProfile(b,new Forms.Profile("나",another.getId()));assertThat((List<?>)academic.schoolSummary(b,LocalDate.of(2027,1,1),LocalDate.of(2027,1,31)).get("events")).isEmpty();assertThat(provider.calls.get()).isEqualTo(1);}
 @Test void removingEarlierRepeatedTitleCannotOverwriteOrDuplicateLaterEvent(){provider.values=List.of(event("occurrence-1","중간고사","2026-04-20","2026-04-24"),event("occurrence-2","중간고사","2026-10-20","2026-10-24"));assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");clock.next();provider.values=List.of(event("occurrence-1","중간고사","2026-10-20","2026-10-24"));assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.findAll()).hasSize(2);assertThat(events.findAll().stream().map(AcademicEvent::getStartDate)).containsExactlyInAnyOrder(LocalDate.of(2026,4,20),LocalDate.of(2026,10,20));}
 static String cohortKey(int year,String value){return year+":"+CalendarSyncService.hash(value);}
 @Test void nextAcademicYearDoesNotCollideWithPreviousRepeatedTitles(){
  provider.values=List.of(event(cohortKey(2026,"one"),"중간고사","2026-04-20","2026-04-24"),event(cohortKey(2026,"two"),"중간고사","2026-10-20","2026-10-24"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");clock.next();
  provider.values=List.of(event(cohortKey(2027,"one"),"중간고사","2027-04-20","2027-04-24"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");assertThat(events.findAll()).hasSize(3);
 }
 @Test void legacyIdentityUpgradesWithoutDuplicateAndMovedDateUpdates(){
  String legacy=CalendarSyncService.hash("stable");
  provider.values=List.of(event(legacy,"개강","2026-03-03","2026-03-03"));
  assertThat(sync.sync(sourceId,period).created()).isEqualTo(1);Long id=events.findAll().getFirst().id;clock.next();
  provider.values=List.of(event("2026:"+legacy,"개강","2026-03-04","2026-03-04"));
  var migration=sync.sync(sourceId,period);assertThat(migration.status()).isEqualTo("SUCCESS");assertThat(migration.created()).isZero();assertThat(migration.updated()).isEqualTo(1);
  assertThat(events.findAll()).singleElement().satisfies(e->{assertThat(e.id).isEqualTo(id);assertThat(e.externalKey).isEqualTo("2026:"+legacy);assertThat(e.startDate).isEqualTo(LocalDate.of(2026,3,4));});
 }
 @Test void legacyPartialYearBackfillRequiresUnchangedRepeatedOccurrences(){
  String first=CalendarSyncService.hash("first"),second=CalendarSyncService.hash("second");
  provider.values=List.of(event(first,"등록","2026-02-02","2026-02-05"));assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");clock.next();
  provider.values=List.of(event("2025:"+first,"등록","2026-02-02","2026-02-05"),event("2025:"+second,"등록","2025-08-02","2025-08-05"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");assertThat(events.findAll()).hasSize(2);
 }
 @Test void repeatedTitleRemovalWithinSourceYearStillFails(){
  provider.values=List.of(event(cohortKey(2026,"one"),"중간고사","2026-04-20","2026-04-24"),event(cohortKey(2026,"two"),"중간고사","2026-10-20","2026-10-24"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");clock.next();
  provider.values=List.of(event(cohortKey(2026,"one"),"중간고사","2026-10-20","2026-10-24"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.findAll()).hasSize(2);
 }
 @Test void unmappedLegacySourceIdentityPreservesPreviousCache(){
  provider.values=List.of(event(CalendarSyncService.hash("missing"),"개강","2026-03-03","2026-03-03"));assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");clock.next();
  provider.values=List.of(event(cohortKey(2026,"different"),"새 일정","2026-04-03","2026-04-03"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("FAILED");assertThat(events.findAll()).hasSize(1);
 }
 @Test void concurrentSyncRunsOneFetch()throws Exception{provider.entered=new CountDownLatch(1);provider.release=new CountDownLatch(1);try(var pool=Executors.newFixedThreadPool(2)){var first=pool.submit(()->sync.sync(sourceId,period));assertThat(provider.entered.await(5,TimeUnit.SECONDS)).isTrue();assertThat(sync.sync(sourceId,period).status()).isEqualTo("SKIPPED_BUSY");provider.release.countDown();assertThat(first.get(5,TimeUnit.SECONDS).status()).isEqualTo("SUCCESS");assertThat(provider.calls.get()).isEqualTo(1);}finally{provider.release.countDown();}}
 @Test void historySkipsInitialTracksUpdatesAndAdditionsAndSurvivesFailure(){
  sync.sync(sourceId,period);assertThat(changes.findTop100ByUniversityIdOrderByIdDesc(school.getId())).isEmpty();clock.next();
  provider.values=List.of(event("winter","겨울 방학 변경","2026-12-29","2027-01-02"),event("new-event","수강 신청","2026-12-30","2026-12-30"));
  assertThat(sync.sync(sourceId,period).status()).isEqualTo("SUCCESS");var history=changes.findTop100ByUniversityIdOrderByIdDesc(school.getId());assertThat(history).hasSize(2);assertThat(history).anySatisfy(c->{assertThat(c.kind).isEqualTo("UPDATED");assertThat(c.beforeText).contains("겨울 방학","2026-12-30");assertThat(c.afterText).contains("겨울 방학 변경","2026-12-29");});
  clock.next();sync.sync(sourceId,period);assertThat(changes.findTop100ByUniversityIdOrderByIdDesc(school.getId())).hasSize(2);
  clock.next();provider.fail=true;sync.sync(sourceId,period);assertThat(changes.findTop100ByUniversityIdOrderByIdDesc(school.getId())).hasSize(2);
  String a=UUID.randomUUID()+"@example.com",b=UUID.randomUUID()+"@example.com";accounts.register(new Forms.Register(a,"SafeCalendarPass42!","가",school.getId()));accounts.register(new Forms.Register(b,"SafeCalendarPass42!","나"));assertThat(changeService.list(a)).hasSize(2);assertThat(changeService.list(b)).isEmpty();
 }
}
