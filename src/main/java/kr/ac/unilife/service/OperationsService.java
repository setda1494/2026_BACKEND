package kr.ac.unilife.service;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import kr.ac.unilife.calendar.*;
import kr.ac.unilife.holiday.*;
@Service
public class OperationsService {
 private final Set<Long> admins;private final AccountService accounts;private final JdbcTemplate db;private final CalendarSourceRepository sources;private final HolidayYearCacheRepository holidays;
 private final HolidayService holidayService;private final CalendarSyncRunRepository runs;private final boolean calendarEnabled,holidayEnabled;
 public OperationsService(@Value("${app.operations.admin-ids:}")String admins,AccountService accounts,JdbcTemplate db,CalendarSourceRepository s,HolidayYearCacheRepository h,CalendarSyncRunRepository runs,HolidayService holidayService,@Value("${app.calendar.sync-enabled:true}")boolean c,@Value("${app.holidays.sync-enabled:${HOLIDAYS_SYNC_ENABLED:true}}")boolean holiday){this.admins=new HashSet<>();Arrays.stream(admins.split(",")).map(String::trim).filter(x->!x.isEmpty()).forEach(x->this.admins.add(Long.parseLong(x)));this.accounts=accounts;this.db=db;sources=s;holidays=h;this.runs=runs;this.holidayService=holidayService;calendarEnabled=c;holidayEnabled=holiday;}
 public boolean allowed(String email){return email!=null&&!admins.isEmpty()&&admins.contains(accounts.current(email).getId());}
 @Transactional(readOnly=true) public Map<String,Object> status(String email){if(!allowed(email))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"운영 상태는 지정된 관리자만 확인할 수 있습니다.");boolean healthy;try{healthy=Integer.valueOf(1).equals(db.queryForObject("select 1",Integer.class));}catch(org.springframework.dao.DataAccessException ex){healthy=false;}return Views.map("dbHealthy",healthy,"calendarEnabled",calendarEnabled,"holidayEnabled",holidayEnabled,"checkedAt",java.time.Instant.now().toString(),"sources",sources.findAll().stream().map(s->Views.map("school",s.getUniversity().getName(),"enabled",s.isEnabled(),"status",s.getSyncStatus(),"lastSuccess",s.getLastSuccessfulSyncAt()==null?"정상 수집 기록 없음":s.getLastSuccessfulSyncAt().toString())).toList(),"runs",runs.findTop20ByOrderByIdDesc().stream().map(r->Views.map("school",r.getSchoolName(),"status",r.getStatus(),"startedAt",r.getStartedAt(),"finishedAt",r.getFinishedAt(),"fetched",r.getFetchedCount(),"created",r.getCreatedCount(),"updated",r.getUpdatedCount())).toList(),"holidayStatus",holidayService.status(),"holidayCaches",holidays.findAll().stream().map(h->Views.map("year",h.getCacheYear(),"source",h.getSource(),"fetchedAt",h.getFetchedAt().toString())).toList(),"usableMiB",new java.io.File(".").getUsableSpace()/1024/1024);}
}
