package kr.ac.unilife.service;
import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;
import kr.ac.unilife.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service @Transactional(readOnly=true)
public class StudyPlanService {
 public record Form(@NotBlank @Size(max=120) String title,@NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,@NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endsAt,@Positive Long itemId){}
 public record Generate(@NotNull @Positive Long itemId,@Min(15) @Max(120) int minutes,@Min(1) @Max(8) int parts){}
 private final AccountService accounts;private final UserRepository users;private final StudySessionRepository sessions;private final CourseRepository courses;private final ItemRepository items;private final Clock clock;
 public StudyPlanService(AccountService a,UserRepository u,StudySessionRepository s,CourseRepository c,ItemRepository i,Clock clock){accounts=a;users=u;sessions=s;courses=c;items=i;this.clock=clock;}
 private static ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
 private StudySession owned(String email,Long id){return sessions.findByIdAndOwnerId(id,accounts.current(email).getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 public Map<String,Object> view(StudySession s){return Views.map("id",s.getId(),"title",s.getTitle(),"startsAt",s.getStartsAt().toString(),"endsAt",s.getEndsAt().toString(),"date",s.getStartsAt().toLocalDate().toString(),"start",s.getStartsAt().toLocalTime().toString(),"end",s.getEndsAt().toLocalTime().toString(),"done",s.isDone(),"nextDone",!s.isDone(),"itemId",s.getItem()==null?"":s.getItem().getId(),"itemTitle",s.getItem()==null?"":s.getItem().getTitle());}
 public List<Map<String,Object>> list(String email){return sessions.findByOwnerIdOrderByStartsAtAsc(accounts.current(email).getId()).stream().map(this::view).toList();}
 public Map<String,Object> one(String email,Long id){return view(owned(email,id));}
 private boolean free(Long user,LocalDateTime start,LocalDateTime end,Long excluding){
  if(!start.toLocalDate().equals(end.toLocalDate()))return false;
  boolean course=courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(user).stream().anyMatch(c->c.getDayOfWeek()==start.getDayOfWeek().getValue()&&start.toLocalTime().isBefore(c.getEndsAt())&&end.toLocalTime().isAfter(c.getStartsAt()));
  return !course&&sessions.findByOwnerIdOrderByStartsAtAsc(user).stream().noneMatch(s->!Objects.equals(s.getId(),excluding)&&start.isBefore(s.getEndsAt())&&end.isAfter(s.getStartsAt()));
 }
 @Transactional public void save(String email,Long id,Form f){var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();StudySession s=id==null?new StudySession():owned(email,id);if(!f.endsAt().isAfter(f.startsAt())||Duration.between(f.startsAt(),f.endsAt()).toMinutes()>480||f.startsAt().getYear()<2000||f.endsAt().getYear()>2100||!free(u.getId(),f.startsAt(),f.endsAt(),id))throw bad("학습 시간은 같은 날 8시간 이내로, 수업·다른 학습 시간과 겹치지 않게 정해 주세요.");WorkItem item=f.itemId()==null?null:items.findByIdAndOwnerId(f.itemId(),u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));s.setOwner(u);s.setItem(item);s.setTitle(f.title().trim());s.setStartsAt(f.startsAt());s.setEndsAt(f.endsAt());sessions.saveAndFlush(s);}
 @Transactional public void done(String email,Long id,boolean done){var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();owned(email,id).setDone(done);}
 @Transactional public void delete(String email,Long id){var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();sessions.delete(owned(email,id));}
 @Transactional public void generate(String email,Generate f){var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();var item=items.findByIdAndOwnerId(f.itemId(),u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(item.getStatus()==Progress.DONE||!sessions.findByItemId(item.getId()).isEmpty())throw bad("완료했거나 이미 학습계획이 연결된 일정입니다.");if(f.minutes()<15||f.minutes()>120||f.parts()<1||f.parts()>8)throw bad("학습 분량을 확인해 주세요.");LocalDateTime now=LocalDateTime.now(clock);LocalDate today=now.toLocalDate();int count=0;for(LocalDate date=today;!date.isAfter(today.plusDays(6))&&count<f.parts();date=date.plusDays(1)){for(LocalDateTime at=date.atTime(9,0);!at.plusMinutes(f.minutes()).isAfter(date.atTime(21,0))&&count<f.parts();at=at.plusMinutes(15)){LocalDateTime end=at.plusMinutes(f.minutes());if(at.isBefore(now)||end.isAfter(item.getDueAt())||!free(u.getId(),at,end,null))continue;count++;String title=item.getTitle();title=title.substring(0,Math.min(title.length(),100))+" · "+count+"/"+f.parts();save(email,null,new Form(title,at,end,item.getId()));}}
  if(count!=f.parts())throw bad("마감 전 7일 이내 공강이 부족합니다. 분량을 줄이거나 직접 시간을 정해 주세요.");
 }
 public List<Map<String,Object>> availability(String email,LocalDate date){return availabilityFor(List.of(accounts.current(email).getId()),date);}
 public List<Map<String,Object>> availabilityFor(List<Long> userIds,LocalDate date){
  List<LocalTime[]> busy=new ArrayList<>();
  for(Long id:userIds){for(var c:courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(id))if(c.getDayOfWeek()==date.getDayOfWeek().getValue())busy.add(new LocalTime[]{c.getStartsAt(),c.getEndsAt()});for(var s:sessions.findByOwnerIdOrderByStartsAtAsc(id))if(s.getStartsAt().toLocalDate().equals(date))busy.add(new LocalTime[]{s.getStartsAt().toLocalTime(),s.getEndsAt().toLocalTime()});}
  List<Map<String,Object>> gaps=new ArrayList<>();LocalDateTime begin=null;
  for(LocalDateTime at=date.atTime(9,0);!at.isAfter(date.atTime(21,0));at=at.plusMinutes(15)){LocalTime point=at.toLocalTime();boolean available=point.isBefore(LocalTime.of(21,0))&&busy.stream().noneMatch(b->point.isBefore(b[1])&&point.plusMinutes(15).isAfter(b[0]));if(available&&begin==null)begin=at;if(!available&&begin!=null){if(Duration.between(begin,at).toMinutes()>=30)gaps.add(Views.map("start",begin.toLocalTime().toString(),"end",at.toLocalTime().toString(),"minutes",Duration.between(begin,at).toMinutes()));begin=null;}}
  return gaps;
 }
}
