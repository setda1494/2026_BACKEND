package kr.ac.unilife.web;
import java.security.Principal;
import java.time.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.domain.Progress;
import kr.ac.unilife.calendar.AcademicChangeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
@Controller
public class EnhancementController {
 private final StudyPlanService study;private final PlannerService planner;private final PreferencesService prefs;private final TeamService teams;private final AcademicChangeService changes;private final OperationsService ops;private final Clock clock;
 public EnhancementController(StudyPlanService s,PlannerService p,PreferencesService f,TeamService t,AcademicChangeService a,OperationsService o,Clock c){study=s;planner=p;prefs=f;teams=t;changes=a;ops=o;clock=c;}
 @GetMapping("/study-plan") String plan(Principal p,Model m,@RequestParam(required=false)Long edit,@RequestParam(required=false)String date){m.addAttribute("sessions",study.list(p.getName()));m.addAttribute("work",planner.items(p.getName(),null).stream().filter(i->!Boolean.TRUE.equals(i.get("done"))).toList());m.addAttribute("form",edit==null?Views.map("title","","startsAt","","endsAt","","itemId",""):study.one(p.getName(),edit));Map<String,Object> form=edit==null?Views.map("itemId",""):study.one(p.getName(),edit);m.addAttribute("itemOptions",planner.items(p.getName(),null).stream().map(i->Views.map("id",i.get("id"),"title",i.get("title"),"selected",i.get("id").toString().equals(form.get("itemId").toString()))).toList());m.addAttribute("action",edit==null?"/study-plan":"/study-plan/"+edit);LocalDate day=parseDate(date);m.addAttribute("availability",study.availability(p.getName(),day));m.addAttribute("selectedDate",day.toString());m.addAttribute("pageTitle","학습계획");return "study-plan";}
 @PostMapping("/study-plan") String create(Principal p,@Valid @ModelAttribute StudyPlanService.Form f){study.save(p.getName(),null,f);return "redirect:/study-plan?saved";}
 @PostMapping("/study-plan/{id}") String update(Principal p,@PathVariable Long id,@Valid @ModelAttribute StudyPlanService.Form f){study.save(p.getName(),id,f);return "redirect:/study-plan?saved";}
 @PostMapping("/study-plan/{id}/done") String done(Principal p,@PathVariable Long id,@RequestParam(defaultValue="true")boolean done){study.done(p.getName(),id,done);return "redirect:/study-plan?saved";}
 @PostMapping("/study-plan/{id}/delete") String delete(Principal p,@PathVariable Long id){study.delete(p.getName(),id);return "redirect:/study-plan?saved";}
 @PostMapping("/study-plan/generate") String generate(Principal p,@Valid @ModelAttribute StudyPlanService.Generate f){study.generate(p.getName(),f);return "redirect:/study-plan?saved";}
 @GetMapping("/preferences") String preferences(Principal p,Model m){m.addAttribute("preferences",prefs.view(p.getName()));m.addAttribute("pageTitle","화면·알림 개인화");return "preferences";}
 @PostMapping("/preferences") String preferences(Principal p,@Valid @ModelAttribute PreferencesService.Form f){prefs.save(p.getName(),f);return "redirect:/preferences?saved";}
 @GetMapping("/academic-changes") String changes(Principal p,Model m){m.addAttribute("changes",changes.list(p.getName()));m.addAttribute("pageTitle","학사일정 변경 내역");return "academic-changes";}
 public record StatusForm(@NotNull Progress status){}
 public record Comment(@NotBlank @Size(max=2000)String body){}
 @PostMapping("/teams/{id}/tasks/{task}/status") String status(Principal p,@PathVariable Long id,@PathVariable Long task,@Valid @ModelAttribute StatusForm f){teams.status(p.getName(),id,task,f.status());return "redirect:/teams/"+id;}
 @PostMapping("/teams/{id}/tasks/{task}/comments") String comment(Principal p,@PathVariable Long id,@PathVariable Long task,@Valid @ModelAttribute Comment f){teams.comment(p.getName(),id,task,f.body());return "redirect:/teams/"+id;}
 @GetMapping("/teams/{id}/availability") String availability(Principal p,@PathVariable Long id,@RequestParam(required=false)String date,Model m){LocalDate day=parseDate(date);m.addAttribute("slots",teams.availability(p.getName(),id,day));m.addAttribute("teamId",id);m.addAttribute("selectedDate",day.toString());m.addAttribute("pageTitle","팀 공통 공강");return "team-availability";}
 @GetMapping("/operations") String operations(Principal p,Model m){m.addAttribute("operations",ops.status(p.getName()));m.addAttribute("pageTitle","운영 상태");return "operations";}
 private LocalDate parseDate(String date){try{LocalDate d=date==null?LocalDate.now(clock):LocalDate.parse(date);if(d.getYear()<2000||d.getYear()>2100)throw new DateTimeException("year");return d;}catch(DateTimeException ex){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"날짜를 확인해 주세요.");}}
}
