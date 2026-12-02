package kr.ac.unilife.web;

import java.security.Principal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import kr.ac.unilife.domain.Kind;
import kr.ac.unilife.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final PlannerService planner;
    private final TeamService teams;
    private final Clock clock;private final PreferencesService prefs;private final StudyPlanService study;
    private final IntegratedCalendarService calendar;
    private final kr.ac.unilife.weather.WeatherService weather;
    public DashboardController(PlannerService planner,TeamService teams,Clock clock,IntegratedCalendarService calendar,kr.ac.unilife.weather.WeatherService weather,PreferencesService prefs,StudyPlanService study) { this.planner=planner; this.teams=teams; this.clock=clock; this.calendar=calendar; this.weather=weather;this.prefs=prefs;this.study=study; }
    @GetMapping("/") String dashboard(Principal p,Model m) {
        LocalDate today=LocalDate.now(clock);
        var weatherView=weather.view(p.getName());m.addAttribute("weather",weatherView);m.addAttribute("preferences",prefs.view(p.getName()));
        m.addAttribute("school",calendar.schoolSummary(p.getName(),today,today.plusDays(30)));
        var all=planner.items(p.getName(),null);
        var open=all.stream().filter(i -> !Boolean.TRUE.equals(i.get("done"))).toList();
        var todayStudy=study.list(p.getName()).stream().filter(s->today.toString().equals(s.get("date"))&&!Boolean.TRUE.equals(s.get("done"))).toList();m.addAttribute("studyToday",todayStudy);
        var dueToday=open.stream().filter(i->i.get("dueAt").toString().startsWith(today.toString())).toList();m.addAttribute("dueToday",dueToday);
        var teamWork=teams.dashboardTasks(p.getName(),today);m.addAttribute("briefTeam",teamWork);
        m.addAttribute("briefSummary","오늘 마감 "+dueToday.size()+"개 · 학습 "+todayStudy.size()+"회 · 확인할 팀 작업 "+teamWork.size()+"개");
        m.addAttribute("today",today.format(DateTimeFormatter.ofPattern("M월 d일"))+" "+Views.DAYS.get(today.getDayOfWeek().getValue()-1));
        var todayClasses=planner.courses(p.getName()).stream().filter(c -> c.get("dayOfWeek").equals(today.getDayOfWeek().getValue())).toList();m.addAttribute("todayCourses",todayClasses);
        m.addAttribute("briefCourses",todayClasses.stream().filter(c->LocalTime.parse(c.get("endsAt").toString()).isAfter(LocalTime.now(clock))).limit(2).toList());
        @SuppressWarnings("unchecked") var schoolEvents=(List<Map<String,Object>>)calendar.schoolSummary(p.getName(),today,today).get("events");m.addAttribute("briefSchool",schoolEvents);
        m.addAttribute("assignments",kind(open,Kind.ASSIGNMENT)); m.addAttribute("exams",kind(open,Kind.EXAM)); m.addAttribute("todos",kind(open,Kind.TODO)); m.addAttribute("events",kind(open,Kind.EVENT));
        m.addAttribute("urgent",open.stream().filter(i -> Boolean.TRUE.equals(i.get("overdue"))||Boolean.TRUE.equals(i.get("dueSoon"))).limit(8).toList());
        m.addAttribute("teams",teams.list(p.getName())); m.addAttribute("openCount",open.size()); m.addAttribute("pageTitle","나의 대시보드"); return "dashboard";
    }
    private List<Map<String,Object>> kind(List<Map<String,Object>> items,Kind kind) { return items.stream().filter(i -> i.get("kind").equals(kind.name())).limit(5).toList(); }
}
