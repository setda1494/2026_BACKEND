package kr.ac.unilife.service;

import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.web.Forms;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PlannerService {
    private final AccountService accounts;
    private final CourseRepository courses;
    private final ItemRepository items;
    private final Clock clock;
    private final StudySessionRepository study;private final UserRepository users;
    public PlannerService(AccountService accounts,CourseRepository courses,ItemRepository items,Clock clock,StudySessionRepository study,UserRepository users) {
        this.accounts=accounts; this.courses=courses; this.items=items; this.clock=clock;this.study=study;this.users=users;
    }
    private Course ownedCourse(Long id,AppUser user) { return courses.findByIdAndOwnerId(id,user.getId()).orElseThrow(PlannerService::missing); }
    private WorkItem ownedItem(Long id,AppUser user) { return items.findByIdAndOwnerId(id,user.getId()).orElseThrow(PlannerService::missing); }
    private static ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"항목을 찾을 수 없습니다."); }
    @Transactional(readOnly=true) public List<Map<String,Object>> courses(String email) {
        return courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(accounts.current(email).getId()).stream().map(Views::course).toList();
    }
    @Transactional(readOnly=true) public Map<String,Object> course(String email,Long id) { return Views.course(ownedCourse(id,accounts.current(email))); }
    public void saveCourse(String email,Long id,Forms.CourseForm f) {
        AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow(); Course c=id==null?new Course():ownedCourse(id,user);
        if(!f.endsAt().isAfter(f.startsAt())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"종료 시간은 시작 시간보다 늦어야 합니다.");
        boolean conflict=courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(user.getId()).stream().anyMatch(other -> !Objects.equals(other.getId(),id)&&other.getDayOfWeek()==f.dayOfWeek()&&f.startsAt().isBefore(other.getEndsAt())&&f.endsAt().isAfter(other.getStartsAt()));
        conflict=conflict||study.findByOwnerIdOrderByStartsAtAsc(user.getId()).stream().anyMatch(s->!s.getStartsAt().toLocalDate().isBefore(LocalDate.now(clock))&&s.getStartsAt().getDayOfWeek().getValue()==f.dayOfWeek()&&f.startsAt().isBefore(s.getEndsAt().toLocalTime())&&f.endsAt().isAfter(s.getStartsAt().toLocalTime()));
        if(conflict) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"같은 요일의 수업 시간과 겹칩니다.");
        c.setOwner(user); c.setTitle(f.title().trim()); c.setDayOfWeek(f.dayOfWeek()); c.setStartsAt(f.startsAt()); c.setEndsAt(f.endsAt()); c.setLocation(f.location()==null?"":f.location().trim()); courses.save(c);
    }
    public void deleteCourse(String email,Long id) {
        Course c=ownedCourse(id,accounts.current(email)); items.findByCourseId(id).forEach(i -> i.setCourse(null)); courses.delete(c);
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> items(String email,Kind kind) {
        return items.findByOwnerIdOrderByDueAtAsc(accounts.current(email).getId()).stream().filter(i -> kind==null||i.getKind()==kind).map(i -> Views.item(i,clock)).toList();
    }
    @Transactional(readOnly=true) public Map<String,Object> item(String email,Long id) { return Views.item(ownedItem(id,accounts.current(email)),clock); }
    public void saveItem(String email,Long id,Forms.ItemForm f) {
        AppUser user=accounts.current(email); WorkItem i=id==null?new WorkItem():ownedItem(id,user);
        Course course=f.courseId()==null?null:ownedCourse(f.courseId(),user);
        i.setOwner(user); i.setCourse(course); i.setTitle(f.title().trim()); i.setKind(f.kind()); i.setDueAt(f.dueAt()); i.setPriority(f.priority()); i.setStatus(f.status()); i.setNotes(f.notes()==null?"":f.notes().trim()); items.save(i);
    }
    public void deleteItem(String email,Long id) { var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();var i=ownedItem(id,u);study.findByItemId(id).forEach(s->s.setItem(null));items.delete(i); }
}
