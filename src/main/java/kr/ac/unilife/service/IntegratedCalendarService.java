package kr.ac.unilife.service;

import java.time.*;
import java.util.*;
import kr.ac.unilife.calendar.AcademicCalendarService;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.holiday.HolidayService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class IntegratedCalendarService {
    private static final Map<String,String> FILTERS=new LinkedHashMap<>();
    static { FILTERS.put("all","전체"); FILTERS.put("school","학교"); FILTERS.put("personal","개인"); FILTERS.put("assignment","과제"); FILTERS.put("exam","시험"); FILTERS.put("team","팀 프로젝트"); FILTERS.put("course","수업"); FILTERS.put("holiday","공휴일·기념일"); FILTERS.put("study","학습계획"); }
    private final AccountService accounts;
    private final ItemRepository items;
    private final CourseRepository courses;
    private final MemberRepository members;
    private final TaskRepository tasks;
    private final AcademicCalendarService academic;
    private final Clock clock;
    private final HolidayService holidays;private final StudySessionRepository study;
    public IntegratedCalendarService(AccountService accounts,ItemRepository items,CourseRepository courses,MemberRepository members,TaskRepository tasks,AcademicCalendarService academic,Clock clock,HolidayService holidays,StudySessionRepository study) {
        this.accounts=accounts; this.items=items; this.courses=courses; this.members=members; this.tasks=tasks; this.academic=academic; this.clock=clock; this.holidays=holidays;this.study=study;
    }
    public static boolean validFilter(String filter) { return FILTERS.containsKey(filter); }
    public Map<String,Object> month(String email,YearMonth month,String filter) {
        LocalDate from=month.atDay(1), to=month.atEndOfMonth();
        Map<String,Object> school=schoolSummary(email,from,to);
        List<Map<String,Object>> events=collect(email,from,to,filter,school);
        List<Map<String,Object>> days=new ArrayList<>();
        LocalDate first=from.minusDays(from.getDayOfWeek().getValue()-1);
        LocalDate last=to.plusDays(7-to.getDayOfWeek().getValue());
        for(LocalDate date=first; !date.isAfter(last); date=date.plusDays(1)) {
            LocalDate day=date; boolean current=YearMonth.from(day).equals(month);
            days.add(Views.map("date",day.toString(),"day",day.getDayOfMonth(),"currentMonth",current,"today",day.equals(LocalDate.now(clock)),"events",current?events.stream().filter(e->!day.isBefore(LocalDate.parse(e.get("startDate").toString()))&&!day.isAfter(LocalDate.parse(e.get("endDate").toString()))).toList():List.of()));
        }
        return Views.map("month",month.toString(),"monthLabel",month.getYear()+"년 "+month.getMonthValue()+"월","previousMonth",month.minusMonths(1).toString(),"nextMonth",month.plusMonths(1).toString(),"todayMonth",YearMonth.now(clock).toString(),"filter",filter,"filters",FILTERS.entrySet().stream().map(e->Views.map("value",e.getKey(),"label",e.getValue(),"active",e.getKey().equals(filter))).toList(),"days",days,"eventCount",events.size(),"hasEvents",!events.isEmpty(),"school",school);
    }
    private List<Map<String,Object>> collect(String email,LocalDate from,LocalDate to,String filter,Map<String,Object> school) {
        Long userId=accounts.current(email).getId();
        List<Map<String,Object>> events=new ArrayList<>();
        if(filter.equals("all")||filter.equals("school")) {
            @SuppressWarnings("unchecked") var official=(List<Map<String,Object>>)school.get("events");
            for(var event:official) {
                LocalDate start=LocalDate.parse(event.get("startDate").toString()), end=LocalDate.parse(event.get("endDate").toString());
                var view=event("school",event.get("title").toString(),start,end,"종일",event.get("sourceUrl").toString(),event.getOrDefault("description","").toString());
                if(Boolean.FALSE.equals(event.get("allDay"))) view.put("time",event.getOrDefault("startTime","").toString());
                view.put("official",true); view.put("id","academic:"+event.getOrDefault("id",start+":"+event.get("title")));
                if(Boolean.FALSE.equals(event.get("allDay"))) { view.put("startTime",event.get("startTime")); view.put("endTime",event.get("endTime")); }
                events.add(view);
            }
        }
        for(WorkItem item:items.findByOwnerIdOrderByDueAtAsc(userId)) {
            String type=switch(item.getKind()) { case ASSIGNMENT -> "assignment"; case EXAM -> "exam"; default -> "personal"; };
            LocalDate date=item.getDueAt().toLocalDate();
            if(matches(filter,type)&&inRange(date,from,to)) events.add(identified(event(type,item.getTitle(),date,date,item.getDueAt().toLocalTime().toString(),"/items/"+item.getId()+"/edit",item.getNotes()),"item:"+item.getId(),item.getDueAt().toLocalTime(),null));
        }
        if(matches(filter,"course")) for(Course course:courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(userId)) {
            for(LocalDate date=from; !date.isAfter(to); date=date.plusDays(1)) if(date.getDayOfWeek().getValue()==course.getDayOfWeek()) events.add(identified(event("course",course.getTitle(),date,date,course.getStartsAt()+"–"+course.getEndsAt(),"/courses/"+course.getId()+"/edit",course.getLocation()),"course:"+course.getId()+":"+date,course.getStartsAt(),course.getEndsAt()));
        }
        if(matches(filter,"team")) for(TeamMember member:members.findByUserIdOrderByIdDesc(userId)) {
            Team team=member.getTeam();
            if(inRange(team.getDeadline(),from,to)) events.add(identified(event("team",team.getName()+" · 프로젝트 마감",team.getDeadline(),team.getDeadline(),"종일","/teams/"+team.getId(),team.getDescription()),"team:"+team.getId(),null,null));
            for(TeamTask task:tasks.findByTeamIdOrderByDueDateAsc(team.getId())) if(inRange(task.getDueDate(),from,to)) events.add(identified(event("team",task.getTitle(),task.getDueDate(),task.getDueDate(),"종일","/teams/"+team.getId(),team.getName()),"task:"+task.getId(),null,null));
        }
        if(matches(filter,"study"))for(var s:study.findByOwnerIdOrderByStartsAtAsc(userId))if(inRange(s.getStartsAt().toLocalDate(),from,to))events.add(identified(event("study",s.getTitle(),s.getStartsAt().toLocalDate(),s.getEndsAt().toLocalDate(),s.getStartsAt().toLocalTime().toString(),"/study-plan?edit="+s.getId(),s.isDone()?"학습 완료":"학습 예정"),"study:"+s.getId(),s.getStartsAt().toLocalTime(),s.getEndsAt().toLocalTime()));
        if(matches(filter,"holiday")) for(var holiday:holidays.events(from,to)) {
            var view=identified(event("holiday",holiday.title(),holiday.date(),holiday.date(),"종일","https://www.data.go.kr/data/15012690/openapi.do",holiday.kinds()),"holiday:"+holiday.key(),null,null);
            view.put("official",!holiday.mock()); view.put("mock",holiday.mock()); view.put("isHoliday",holiday.isHoliday());events.add(view);
        }
        events.sort(Comparator.comparing((Map<String,Object> e)->e.get("startDate").toString()).thenComparing(e->e.get("time").toString()).thenComparing(e->e.get("title").toString()));
        return events;
    }
    public Map<String,Object> holidayStatus() { return holidays.status(); }
    /** Range is start-inclusive/end-exclusive, matching FullCalendar; all stored wall times are KST. */
    public List<Map<String,Object>> feed(String email,LocalDate from,LocalDate until,String filter) {
        if(from==null||until==null||!until.isAfter(from)||until.isAfter(from.plusDays(93))||from.getYear()<1900||until.isAfter(LocalDate.of(2101,1,1))||!validFilter(filter)) throw new IllegalArgumentException("Invalid calendar range");
        var rows=collect(email,from,until.minusDays(1),filter,schoolSummary(email,from,until.minusDays(1)));
        Map<String,Map<String,Object>> unique=new LinkedHashMap<>();
        for(var event:rows) {
            boolean timed=event.get("startTime")!=null&&!event.get("startTime").toString().isBlank();
            String start=event.get("startDate").toString(),end=event.get("endDate").toString();
            Map<String,Object> result=Views.map("id",event.get("id"),"title",event.get("title"),"allDay",!timed,"start",timed?start+"T"+LocalTime.parse(event.get("startTime").toString())+"+09:00":start,
                "url",event.get("url"),"classNames",List.of("calendar-kind-"+event.get("type")),"extendedProps",Views.map("type",event.get("type"),"typeLabel",event.get("typeLabel"),"description",event.get("description"),"official",event.get("official"),"mock",Boolean.TRUE.equals(event.get("mock")),"isHoliday",Boolean.TRUE.equals(event.get("isHoliday")),"readOnly",Set.of("school","holiday").contains(event.get("type").toString())));
            if(!timed) result.put("end",LocalDate.parse(end).plusDays(1).toString());
            else if(event.get("endTime")!=null&&!event.get("endTime").toString().isBlank()) result.put("end",end+"T"+LocalTime.parse(event.get("endTime").toString())+"+09:00");
            unique.putIfAbsent(result.get("id").toString(),result);
        }
        return List.copyOf(unique.values());
    }
    private static Map<String,Object> identified(Map<String,Object> event,String id,LocalTime start,LocalTime end) {
        event.put("id",id); if(start!=null)event.put("startTime",start.toString()); if(end!=null)event.put("endTime",end.toString()); return event;
    }
    public Map<String,Object> schoolSummary(String email,LocalDate from,LocalDate to) {
        var summary=new LinkedHashMap<>(academic.schoolSummary(email,from,to));
        summary.put("manualFallback",!"ACTIVE".equals(summary.get("supportStatus")));
        summary.put("hasSynced",!Objects.toString(summary.get("lastSuccessfulSyncAt"),"").isBlank());
        return summary;
    }
    private static boolean matches(String filter,String type) { return filter.equals("all")||filter.equals(type); }
    private static boolean inRange(LocalDate date,LocalDate from,LocalDate to) { return !date.isBefore(from)&&!date.isAfter(to); }
    private static Map<String,Object> event(String type,String title,LocalDate start,LocalDate end,String time,String url,String description) {
        return Views.map("type",type,"typeLabel",FILTERS.get(type),"title",title,"startDate",start.toString(),"endDate",end.toString(),"time",time,"url",url,"description",description,"official",false);
    }
}
