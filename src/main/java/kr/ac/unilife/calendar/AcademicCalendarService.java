package kr.ac.unilife.calendar;
import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.AccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AcademicCalendarService {
 private final AccountService accounts; private final AcademicEventRepository events; private final CalendarSourceRepository sources;
 public AcademicCalendarService(AccountService accounts,AcademicEventRepository events,CalendarSourceRepository sources){this.accounts=accounts;this.events=events;this.sources=sources;}
 @Transactional(readOnly=true) public Map<String,Object> schoolSummary(String email,LocalDate from,LocalDate to){
  if(from==null||to==null||to.isBefore(from)||to.isAfter(from.plusYears(2)))throw new IllegalArgumentException("Invalid calendar period");
  University u=accounts.current(email).getUniversity();Map<String,Object> m=new LinkedHashMap<>();m.put("selected",u!=null);m.put("events",List.of());m.put("universityName",u==null?"학교 미선택":u.getName());m.put("supportStatus",u==null?"MANUAL_ONLY":u.getCalendarSupportStatus());m.put("supportLabel",u==null?"학교를 선택해 주세요":label(u.getCalendarSupportStatus()));m.put("officialUrl",u==null?null:Optional.ofNullable(u.getCalendarSourceUrl()).filter(s->!s.isBlank()).orElse(u.getHasOfficialWebsite()?u.getOfficialWebsite():null));m.put("lastSuccessfulSyncAt","");
  if(u!=null){sources.findByUniversityId(u.getId()).ifPresent(s->{m.put("officialUrl",s.sourceUrl);m.put("lastSuccessfulSyncAt",s.lastSuccessfulSyncAt==null?"":java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'KST'").withZone(ZoneId.of("Asia/Seoul")).format(s.lastSuccessfulSyncAt));});m.put("events",events.inPeriod(u.getId(),from,to).stream().map(e->{Map<String,Object> x=new LinkedHashMap<>();x.put("id",e.id);x.put("title",e.title);x.put("description",e.description);x.put("startDate",e.startDate.toString());x.put("endDate",e.endDate.toString());x.put("sourceUrl",e.sourceUrl);x.put("allDay",e.allDay);x.put("startTime",e.startTime==null?"":e.startTime.toString());x.put("endTime",e.endTime==null?"":e.endTime.toString());return x;}).toList());}
  m.put("hasOfficialUrl",m.get("officialUrl")!=null&&!m.get("officialUrl").toString().isBlank());
  return m;
 }
 private String label(String s){return switch(s){case "ACTIVE"->"공식 일정 자동 연동";case "DEGRADED"->"연동 오류 · 이전 정상 일정 표시";case "DISABLED"->"자동 연동 중단";case "PENDING"->"공식 연동 준비 중";default->"자동 연동 미지원 · 수동 등록 가능";};}
}
