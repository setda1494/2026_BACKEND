package kr.ac.unilife.calendar;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import kr.ac.unilife.domain.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CalendarSyncService {
    private final CalendarSourceRepository sources;
    private final AcademicEventRepository events;
    private final CalendarSyncRunRepository runs;
    private final UniversityRepository universities;
    private final List<UniversityCalendarProvider> providers;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private final AcademicChangeRepository changes;
    private final long cooldownSeconds;
    private final Map<Long,ReentrantLock> locks=new ConcurrentHashMap<>();
    public record Result(String status,int fetched,int created,int updated) {}
    public CalendarSyncService(CalendarSourceRepository sources,AcademicEventRepository events,CalendarSyncRunRepository runs,UniversityRepository universities,List<UniversityCalendarProvider> providers,org.springframework.transaction.PlatformTransactionManager manager,Clock clock,AcademicChangeRepository changes,@Value("${app.calendar.cooldown-seconds:900}")long cooldownSeconds) {
        this.sources=sources;this.events=events;this.runs=runs;this.universities=universities;this.providers=providers;this.transactions=new TransactionTemplate(manager);this.clock=clock;this.changes=changes;this.cooldownSeconds=Math.max(0,cooldownSeconds);
    }
    public void initializeSources() {
        transactions.executeWithoutResult(tx->{
            for(University u:universities.findAll()) {
                var provider=providers.stream().filter(p->p.supports(u)).findFirst();
                if(provider.isEmpty()) {
                    if(!Set.of("seoul-national-main","korea-seoul").contains(u.getCatalogKey())&&"PENDING".equals(u.getCalendarSupportStatus()))u.setCalendarSupportStatus("MANUAL_ONLY");
                    continue;
                }
                var metadata=provider.get().getSourceMetadata();
                if(sources.findBySourceIdentifier(metadata.providerId()).isEmpty()) {
                    UniversityCalendarSource s=new UniversityCalendarSource();s.university=u;s.providerType=metadata.providerType();s.sourceIdentifier=metadata.providerId();s.sourceUrl=metadata.sourceUrl().toString();s.enabled=true;sources.save(s);
                }
            }
        });
    }
    public List<Result> syncAll() {
        initializeSources();
        int year=LocalDate.now(clock.withZone(ZoneId.of("Asia/Seoul"))).getYear();
        var period=new UniversityCalendarProvider.Period(LocalDate.of(year,1,1),LocalDate.of(year,12,31));
        return sources.findByEnabledTrue().stream().map(s->sync(s.id,period)).toList();
    }
    public Result sync(Long sourceId,UniversityCalendarProvider.Period period) {
        ReentrantLock lock=locks.computeIfAbsent(sourceId,key->new ReentrantLock());
        if(!lock.tryLock())return new Result("SKIPPED_BUSY",0,0,0);
        try {
            Claim claim=transactions.execute(tx->{
                UniversityCalendarSource s=sources.lockById(sourceId).orElseThrow();
                Instant now=clock.instant();
                if(!s.enabled||s.lastAttemptAt!=null&&(now.isBefore(s.lastAttemptAt.plusSeconds(cooldownSeconds))||"RUNNING".equals(s.syncStatus)&&now.isBefore(s.lastAttemptAt.plusSeconds(300))))return null;
                UniversityCalendarProvider provider=providers.stream().filter(p->p.supports(s.university)&&p.getSourceMetadata().providerId().equals(s.sourceIdentifier)).findFirst().orElse(null);
                if(provider==null)return null;
                s.lastAttemptAt=now;s.syncStatus="RUNNING";
                CalendarSyncRun run=new CalendarSyncRun();run.source=s;run.startedAt=now;run.status="RUNNING";runs.saveAndFlush(run);
                return new Claim(s,provider,run.id);
            });
            if(claim==null)return new Result("SKIPPED_COOLDOWN_OR_DISABLED",0,0,0);
            try {
                if(!claim.provider.validateSource())throw new IllegalStateException("Official source policy validation failed");
                List<UniversityCalendarProvider.Event> fetched=claim.provider.fetchEvents(claim.source.university,period);
                validate(fetched,claim.provider,period);
                return transactions.execute(tx->{
                    UniversityCalendarSource source=sources.lockById(sourceId).orElseThrow();
                    if(!source.enabled)throw new IllegalStateException("Source disabled during sync");
                    List<AcademicEvent> previous=events.findBySourceId(sourceId);
                    Map<String,AcademicEvent> priorByKey=reconcileSourceCohorts(previous,fetched);
                    int created=0,updated=0;Instant now=clock.instant();
                    for(var value:fetched) {
                        var prior=Optional.ofNullable(priorByKey.get(value.externalKey()));
                        AcademicEvent event=prior.orElseGet(AcademicEvent::new);
                        String hash=hash(value.title()+"\n"+value.description()+"\n"+value.startDate()+"\n"+value.endDate()+"\n"+value.startTime()+"\n"+value.endTime()+"\n"+value.allDay()+"\n"+value.category()+"\n"+value.sourceUrl());
                        boolean contentChanged=prior.isEmpty()||!hash.equals(event.contentHash);
                        boolean changed=contentChanged||!value.externalKey().equals(event.externalKey);
                        if(prior.isEmpty())created++;else if(changed)updated++;
                        AcademicChange pendingChange=null;
                        if(contentChanged&&source.lastSuccessfulSyncAt!=null) {
                            AcademicChange change=new AcademicChange();change.universityId=source.university.getId();change.kind=prior.isEmpty()?"ADDED":"UPDATED";change.title=value.title();change.beforeText=prior.isEmpty()?"":snapshot(event);change.afterText=value.title()+"\n"+value.startDate()+" ~ "+value.endDate()+" "+Objects.toString(value.startTime(),"")+" ~ "+Objects.toString(value.endTime(),"")+"\n"+Objects.toString(value.description(),"")+"\n"+value.category()+" · "+(value.allDay()?"종일":"시간 지정")+"\n"+value.sourceUrl();change.sourceUrl=value.sourceUrl();change.changedAt=now;
                            pendingChange=change;
                        }
                        event.university=source.university;event.source=source;event.externalKey=value.externalKey();event.title=value.title();event.description=value.description()==null?"":value.description();event.startDate=value.startDate();event.endDate=value.endDate();event.startTime=value.startTime();event.endTime=value.endTime();event.allDay=value.allDay();event.category=value.category();event.sourceUrl=value.sourceUrl();event.contentHash=hash;event.status="ACTIVE";event.lastSeenAt=now;
                        if(changed)event.updatedAt=now;
                        // A validated complete fetch updates known entries; absence alone never proves cancellation.
                        events.saveAndFlush(event);
                        if(pendingChange!=null){pendingChange.eventId=event.id;changes.save(pendingChange);}
                    }
                    source.lastSuccessfulSyncAt=now;source.syncStatus="SUCCESS";source.university.setCalendarSupportStatus("ACTIVE");
                    CalendarSyncRun run=runs.findById(claim.runId).orElseThrow();run.status="SUCCESS";run.finishedAt=now;run.fetchedCount=fetched.size();run.createdCount=created;run.updatedCount=updated;
                    return new Result("SUCCESS",fetched.size(),created,updated);
                });
            } catch(Exception failure) {
                transactions.executeWithoutResult(tx->{
                    UniversityCalendarSource source=sources.lockById(sourceId).orElseThrow();source.syncStatus="FAILED";source.university.setCalendarSupportStatus("DEGRADED");
                    CalendarSyncRun run=runs.findById(claim.runId).orElseThrow();run.status="FAILED";run.finishedAt=clock.instant();run.errorSummary="Official source fetch or validation failed ("+failure.getClass().getSimpleName()+")";
                });
                return new Result("FAILED",0,0,0);
            }
        } finally {lock.unlock();}
    }
    /** Complete source-year cohorts prevent one academic year's titles colliding with the next. */
    private Map<String,AcademicEvent> reconcileSourceCohorts(List<AcademicEvent> previous,List<UniversityCalendarProvider.Event> incoming) {
        boolean cohorts=incoming.stream().anyMatch(value->sourceYear(value.externalKey())!=null);
        Map<String,UniversityCalendarProvider.Event> values=new HashMap<>();
        Map<String,String> legacyKeys=new HashMap<>();
        Set<String> fetchedYears=new HashSet<>();
        for(var value:incoming) {
            values.put(value.externalKey(),value);
            if(cohorts) {
                String year=sourceYear(value.externalKey());
                if(year==null)throw new IllegalStateException("Mixed source-year identities");
                fetchedYears.add(year);legacyKeys.put(value.externalKey().substring(5),value.externalKey());
            }
        }
        Map<String,AcademicEvent> byKey=new HashMap<>();
        Map<String,List<AcademicEvent>> oldGroups=new HashMap<>();
        Map<String,Long> newGroups=new HashMap<>();
        for(var value:incoming) newGroups.merge((cohorts?sourceYear(value.externalKey()):"")+"|"+value.title(),1L,Long::sum);
        for(var old:previous) {
            String key=old.externalKey,year=cohorts?sourceYear(key):"";
            if(cohorts&&year==null) {
                key=legacyKeys.get(old.externalKey);
                if(key==null)throw new IllegalStateException("Unmapped legacy source identity; previous data retained");
                year=sourceYear(key);
            }
            if(byKey.put(key,old)!=null)throw new IllegalStateException("Duplicate old source identity");
            if(!cohorts||fetchedYears.contains(year))oldGroups.computeIfAbsent(year+"|"+old.title,ignored->new ArrayList<>()).add(old);
        }
        oldGroups.forEach((group,oldValues)->{
            long count=oldValues.size(),next=newGroups.getOrDefault(group,0L);
            if(Math.max(count,next)<=1||count==next)return;
            // One-time legacy cache expansion is safe only when every existing repeated occurrence stays unchanged.
            boolean safeLegacyExpansion=cohorts&&next>count&&oldValues.stream().allMatch(old->{
                if(sourceYear(old.externalKey)!=null)return false;
                var value=values.get(legacyKeys.get(old.externalKey));
                return value!=null&&old.title.equals(value.title())&&old.startDate.equals(value.startDate())&&old.endDate.equals(value.endDate());
            });
            if(!safeLegacyExpansion)throw new IllegalStateException("Ambiguous repeated-title source change; previous data retained");
        });
        return byKey;
    }
    private static String sourceYear(String key) {
        return key!=null&&key.matches("[0-9]{4}:[0-9a-f]{64}")?key.substring(0,4):null;
    }
    private void validate(List<UniversityCalendarProvider.Event> values,UniversityCalendarProvider provider,UniversityCalendarProvider.Period period) {
        if(values==null||values.isEmpty()||values.size()>5000)throw new IllegalStateException("Empty or oversized official calendar; previous data retained");
        Set<String> keys=new HashSet<>();String source=provider.getSourceMetadata().sourceUrl().toString();
        for(var value:values)if(!keys.add(value.externalKey())||value.externalKey().length()>100||!source.equals(value.sourceUrl())||value.description()!=null&&value.description().length()>2000||value.category()==null||value.category().length()>30||value.startDate().isBefore(period.from().minusYears(1))||value.endDate().isAfter(period.to().plusYears(1)))throw new IllegalStateException("Malformed or duplicate source event");
    }
    private static String snapshot(AcademicEvent e){return e.title+"\n"+e.startDate+" ~ "+e.endDate+" "+Objects.toString(e.startTime,"")+" ~ "+Objects.toString(e.endTime,"")+"\n"+e.description+"\n"+e.category+" · "+(e.allDay?"종일":"시간 지정")+"\n"+e.sourceUrl;}
    static String hash(String input) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private record Claim(UniversityCalendarSource source,UniversityCalendarProvider provider,Long runId) {}
}
