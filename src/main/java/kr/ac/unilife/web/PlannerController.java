package kr.ac.unilife.web;

import java.security.Principal;
import java.util.*;
import jakarta.validation.Valid;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class PlannerController {
    private final PlannerService planner;private final StudyPlanService study;private final java.time.Clock clock;
    public PlannerController(PlannerService planner,StudyPlanService study,java.time.Clock clock) { this.planner=planner;this.study=study;this.clock=clock; }
    @GetMapping("/courses") String courses(Principal p,Model m) {
        var courses=planner.courses(p.getName());m.addAttribute("freeToday",study.availability(p.getName(),java.time.LocalDate.now(clock)));
        courses.forEach(course -> course.put("tone",Math.floorMod(((Number)course.get("id")).longValue(),5)));
        m.addAttribute("courses",courses);
        m.addAttribute("week",Views.map("days",days(courses,1,5)));
        m.addAttribute("weekend",Views.map("days",days(courses,6,7)));
        m.addAttribute("hasWeekend",courses.stream().anyMatch(c -> ((Number)c.get("dayOfWeek")).intValue()>5));
        m.addAttribute("pageTitle","주간 시간표"); return "courses";
    }
    private List<Map<String,Object>> days(List<Map<String,Object>> courses,int start,int end) {
        return java.util.stream.IntStream.rangeClosed(start,end).mapToObj(day -> Views.map("day",Views.DAYS.get(day-1),"courses",courses.stream().filter(c -> c.get("dayOfWeek").equals(day)).toList())).toList();
    }
    @GetMapping("/courses/new") String newCourse(Model m) { return courseForm(m,Views.map("title","","dayOfWeek",1,"startsAt","09:00","endsAt","10:00","location",""),"/courses",false); }
    @GetMapping("/courses/{id}/edit") String editCourse(Principal p,@PathVariable Long id,Model m) { return courseForm(m,planner.course(p.getName(),id),"/courses/"+id,true); }
    private String courseForm(Model m,Map<String,Object> form,String action,boolean editing) {
        m.addAttribute("form",form); m.addAttribute("action",action); m.addAttribute("editing",editing); m.addAttribute("pageTitle",editing?"수업 수정":"수업 등록");
        m.addAttribute("days",java.util.stream.IntStream.rangeClosed(1,7).mapToObj(i -> Views.map("value",i,"label",Views.DAYS.get(i-1),"selected",Objects.equals(form.get("dayOfWeek"),i))).toList()); return "course-form";
    }
    @PostMapping("/courses") String createCourse(Principal p,@Valid @ModelAttribute Forms.CourseForm f) { planner.saveCourse(p.getName(),null,f); return "redirect:/courses"; }
    @PostMapping("/courses/{id}") String updateCourse(Principal p,@PathVariable Long id,@Valid @ModelAttribute Forms.CourseForm f) { planner.saveCourse(p.getName(),id,f); return "redirect:/courses"; }
    @PostMapping("/courses/{id}/delete") String deleteCourse(Principal p,@PathVariable Long id) { planner.deleteCourse(p.getName(),id); return "redirect:/courses"; }
    @GetMapping("/items") String items(Principal p,@RequestParam(required=false) Kind kind,Model m) {
        var items=planner.items(p.getName(),kind);
        items.forEach(item -> item.put("nextStatus",Boolean.TRUE.equals(item.get("done"))?"PLANNED":"DONE"));
        m.addAttribute("isTodoView",kind==Kind.TODO); m.addAttribute("itemCount",items.size());
        m.addAttribute("items",items); m.addAttribute("pageTitle",kind==null?"모든 일정":kind.getLabel());
        m.addAttribute("kindQuery",kind==null?"":"?kind="+kind.name()); return "items";
    }
    @GetMapping("/items/new") String newItem(Principal p,@RequestParam(defaultValue="ASSIGNMENT") Kind kind,@RequestParam(required=false) String date,Model m) {
        String initial="";
        if(date!=null) try {
            java.time.LocalDateTime value=java.time.LocalDateTime.parse(date);
            if(value.getYear()<1900||value.getYear()>2100) throw new java.time.DateTimeException("year");
            initial=value.toString();
        } catch(java.time.DateTimeException invalid) { throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"올바른 일정 날짜를 선택해 주세요."); }
        return itemForm(p,m,Views.map("title","","kind",kind.name(),"dueAt",initial,"priority","NORMAL","status","PLANNED","notes","","courseId",""),"/items",false);
    }
    @GetMapping("/items/{id}/edit") String editItem(Principal p,@PathVariable Long id,Model m) { return itemForm(p,m,planner.item(p.getName(),id),"/items/"+id,true); }
    private String itemForm(Principal p,Model m,Map<String,Object> form,String action,boolean editing) {
        m.addAttribute("form",form); m.addAttribute("action",action); m.addAttribute("editing",editing); m.addAttribute("pageTitle",editing?"일정 수정":"일정 등록");
        m.addAttribute("kinds",Views.options(Kind.values(),Kind.valueOf(form.get("kind").toString())));
        m.addAttribute("priorities",Views.options(Priority.values(),Priority.valueOf(form.get("priority").toString())));
        m.addAttribute("statuses",Views.options(Progress.values(),Progress.valueOf(form.get("status").toString())));
        m.addAttribute("courseOptions",planner.courses(p.getName()).stream().map(c -> Views.map("id",c.get("id"),"title",c.get("title"),"selected",c.get("id").toString().equals(form.get("courseId").toString()))).toList()); return "item-form";
    }
    private String itemRedirect(Kind kind) { return "redirect:/items?kind="+kind.name(); }
    @PostMapping("/items") String createItem(Principal p,@Valid @ModelAttribute Forms.ItemForm f) { planner.saveItem(p.getName(),null,f); return itemRedirect(f.kind()); }
    @PostMapping("/items/{id}") String updateItem(Principal p,@PathVariable Long id,@Valid @ModelAttribute Forms.ItemForm f) { planner.saveItem(p.getName(),id,f); return itemRedirect(f.kind()); }
    @PostMapping("/items/{id}/delete") String deleteItem(Principal p,@PathVariable Long id) { planner.deleteItem(p.getName(),id); return "redirect:/items"; }
}
