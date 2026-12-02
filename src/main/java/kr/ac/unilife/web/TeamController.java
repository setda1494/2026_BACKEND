package kr.ac.unilife.web;

import java.security.Principal;
import java.util.*;
import jakarta.validation.Valid;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class TeamController {
    private final TeamService teams;
    public TeamController(TeamService teams) { this.teams=teams; }
    @GetMapping("/teams") String list(Principal p,Model m) { m.addAttribute("teams",teams.list(p.getName())); m.addAttribute("pageTitle","팀 프로젝트"); return "teams"; }
    @GetMapping("/teams/new") String createForm(Model m) { m.addAttribute("form",Views.map("name","","deadline","","description","")); m.addAttribute("action","/teams"); m.addAttribute("pageTitle","팀 프로젝트 만들기"); return "team-form"; }
    @PostMapping("/teams") String create(Principal p,@Valid @ModelAttribute Forms.TeamForm f) { return redirect(teams.create(p.getName(),f)); }
    @PostMapping("/teams/join") String join(Principal p,@Valid @ModelAttribute Forms.Join f) { return redirect(teams.join(p.getName(),f.code())); }
    @GetMapping("/teams/{id}") String detail(Principal p,@PathVariable Long id,Model m) {
        var team=teams.detail(p.getName(),id); m.addAttribute("team",team); m.addAttribute("pageTitle",team.get("name")); return "team-detail";
    }
    @GetMapping("/teams/{id}/edit") String edit(Principal p,@PathVariable Long id,Model m) {
        var team=teams.detail(p.getName(),id);
        if(!Boolean.TRUE.equals(team.get("isOwner"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"팀장만 변경할 수 있습니다.");
        m.addAttribute("form",team); m.addAttribute("action","/teams/"+id); m.addAttribute("pageTitle","팀 프로젝트 수정"); return "team-form";
    }
    @PostMapping("/teams/{id}") String update(Principal p,@PathVariable Long id,@Valid @ModelAttribute Forms.TeamForm f) { teams.update(p.getName(),id,f); return redirect(id); }
    @PostMapping("/teams/{id}/delete") String delete(Principal p,@PathVariable Long id) { teams.delete(p.getName(),id); return "redirect:/teams"; }
    @PostMapping("/teams/{id}/leave") String leave(Principal p,@PathVariable Long id) { teams.leave(p.getName(),id); return "redirect:/teams"; }
    @PostMapping("/teams/{id}/members/{userId}/remove") String remove(Principal p,@PathVariable Long id,@PathVariable Long userId) { teams.remove(p.getName(),id,userId); return redirect(id); }
    @GetMapping("/teams/{id}/tasks/new") String newTask(Principal p,@PathVariable Long id,Model m) { return taskForm(p,id,m,Views.map("title","","dueDate","","priority","NORMAL","status","PLANNED","assigneeId",""),"/teams/"+id+"/tasks"); }
    @GetMapping("/teams/{id}/tasks/{taskId}/edit") String editTask(Principal p,@PathVariable Long id,@PathVariable Long taskId,Model m) { return taskForm(p,id,m,teams.task(p.getName(),id,taskId),"/teams/"+id+"/tasks/"+taskId); }
    @SuppressWarnings("unchecked")
    private String taskForm(Principal p,Long id,Model m,Map<String,Object> form,String action) {
        var team=teams.detail(p.getName(),id); var members=(List<Map<String,Object>>)team.get("members");
        m.addAttribute("team",team); m.addAttribute("form",form); m.addAttribute("action",action); m.addAttribute("pageTitle","팀 작업 등록·수정");
        m.addAttribute("priorities",Views.options(Priority.values(),Priority.valueOf(form.get("priority").toString())));
        m.addAttribute("statuses",Views.options(Progress.values(),Progress.valueOf(form.get("status").toString())));
        m.addAttribute("memberOptions",members.stream().map(member -> Views.map("id",member.get("id"),"name",member.get("name"),"selected",member.get("id").toString().equals(form.get("assigneeId").toString()))).toList()); return "task-form";
    }
    @PostMapping("/teams/{id}/tasks") String createTask(Principal p,@PathVariable Long id,@Valid @ModelAttribute Forms.TaskForm f) { teams.saveTask(p.getName(),id,null,f); return redirect(id); }
    @PostMapping("/teams/{id}/tasks/{taskId}") String updateTask(Principal p,@PathVariable Long id,@PathVariable Long taskId,@Valid @ModelAttribute Forms.TaskForm f) { teams.saveTask(p.getName(),id,taskId,f); return redirect(id); }
    @PostMapping("/teams/{id}/tasks/{taskId}/delete") String deleteTask(Principal p,@PathVariable Long id,@PathVariable Long taskId) { teams.deleteTask(p.getName(),id,taskId); return redirect(id); }
    private String redirect(Long id) { return "redirect:/teams/"+id; }
}
