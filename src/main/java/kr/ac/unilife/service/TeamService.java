package kr.ac.unilife.service;

import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.web.Forms;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class TeamService {
    private final AccountService accounts;
    private final TeamRepository teams;
    private final MemberRepository members;
    private final TaskRepository tasks;
    private final ChatRepository chats;
    private final TeamActivityRepository activity;private final java.time.Clock clock;private final StudyPlanService study;
    public TeamService(AccountService accounts,TeamRepository teams,MemberRepository members,TaskRepository tasks,ChatRepository chats,TeamActivityRepository activity,java.time.Clock clock,StudyPlanService study) {
        this.accounts=accounts; this.teams=teams; this.members=members; this.tasks=tasks; this.chats=chats;this.activity=activity;this.clock=clock;this.study=study;
    }
    private static ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"팀 또는 작업을 찾을 수 없습니다."); }
    Team memberTeam(Long id,AppUser user) {
        if(!members.existsByTeamIdAndUserId(id,user.getId())) throw missing();
        return teams.findById(id).orElseThrow(TeamService::missing);
    }
    Team writableTeam(Long id,AppUser user) {
        // Serialize membership changes and assignment checks on the same parent row.
        Team t=teams.lockById(id).orElseThrow(TeamService::missing);
        if(!members.existsByTeamIdAndUserId(id,user.getId())) throw missing();
        return t;
    }
    private void owner(Team team,AppUser user) {
        if(!team.getOwner().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"팀장만 변경할 수 있습니다.");
    }
    private Map<String,Object> summary(Team t) {
        List<TeamTask> work=tasks.findByTeamIdOrderByDueDateAsc(t.getId()); long done=work.stream().filter(x -> x.getStatus()==Progress.DONE).count();
        return Views.map("id",t.getId(),"name",t.getName(),"description",t.getDescription(),"deadline",t.getDeadline().toString(),
            "total",work.size(),"completed",done,"percent",work.isEmpty()?0:done*100/work.size(),"memberCount",members.findByTeamIdOrderByIdAsc(t.getId()).size());
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> list(String email) {
        return members.findByUserIdOrderByIdDesc(accounts.current(email).getId()).stream().map(m -> summary(m.getTeam())).toList();
    }
    @Transactional(readOnly=true) public Map<String,Object> detail(String email,Long id) {
        AppUser user=accounts.current(email); Team t=memberTeam(id,user); Map<String,Object> view=summary(t);
        view.put("inviteCode",t.getInviteCode()); view.put("isOwner",t.getOwner().getId().equals(user.getId()));
        view.put("tasks",tasks.findByTeamIdOrderByDueDateAsc(id).stream().map(Views::task).toList());
        var work=tasks.findByTeamIdOrderByDueDateAsc(id);
        view.put("board",Arrays.stream(Progress.values()).map(status->Views.map("label",status.getLabel(),"tasks",work.stream().filter(x->x.getStatus()==status).map(x->{var m=Views.task(x);m.put("statuses",Views.options(Progress.values(),x.getStatus()));return m;}).toList())).toList());
        view.put("activity",activity.findTop100ByTeamIdOrderByIdDesc(id).stream().map(x->Views.map("actor",x.getActor(),"taskTitle",x.getTaskTitle(),"body",x.getBody(),"at",java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm 'KST'").withZone(java.time.ZoneId.of("Asia/Seoul")).format(x.getCreatedAt()),"comment",x.getKind().equals("COMMENT"))).toList());
        view.put("members",members.findByTeamIdOrderByIdAsc(id).stream().map(m -> Views.map("id",m.getUser().getId(),"name",m.getUser().getName(),"owner",m.getUser().getId().equals(t.getOwner().getId()))).toList());
        return view;
    }
    public Long create(String email,Forms.TeamForm f) {
        AppUser user=accounts.current(email); Team t=new Team(); t.setOwner(user); t.setInviteCode(UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        apply(t,f); teams.saveAndFlush(t); TeamMember m=new TeamMember(); m.setTeam(t); m.setUser(user); members.save(m); return t.getId();
    }
    private void apply(Team t,Forms.TeamForm f) { t.setName(f.name().trim()); t.setDeadline(f.deadline()); t.setDescription(f.description()==null?"":f.description().trim()); }
    public void update(String email,Long id,Forms.TeamForm f) { AppUser u=accounts.current(email); Team t=writableTeam(id,u); owner(t,u); apply(t,f); }
    public Long join(String email,String code) {
        AppUser user=accounts.current(email); Team t=teams.lockByInviteCode(code.trim().toUpperCase(Locale.ROOT)).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"참가 코드를 확인해 주세요."));
        if(!members.existsByTeamIdAndUserId(t.getId(),user.getId())) { TeamMember m=new TeamMember(); m.setTeam(t); m.setUser(user); members.saveAndFlush(m); }
        return t.getId();
    }
    public void remove(String email,Long teamId,Long userId) {
        AppUser user=accounts.current(email); Team t=writableTeam(teamId,user); owner(t,user); removeMember(t,userId);
    }
    private void removeMember(Team t,Long userId) {
        if(t.getOwner().getId().equals(userId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"팀장은 탈퇴할 수 없습니다. 팀을 삭제해 주세요.");
        TeamMember m=members.findByTeamIdAndUserId(t.getId(),userId).orElseThrow(TeamService::missing);
        tasks.findByTeamIdAndAssigneeId(t.getId(),userId).forEach(task -> task.setAssignee(null)); members.delete(m);
    }
    public void leave(String email,Long id) { AppUser u=accounts.current(email); removeMember(writableTeam(id,u),u.getId()); }
    public void delete(String email,Long id) { AppUser u=accounts.current(email); Team t=writableTeam(id,u); owner(t,u); activity.deleteByTeamId(id); chats.deleteByTeamId(id); tasks.deleteByTeamId(id); members.deleteByTeamId(id); teams.delete(t); }
    @Transactional(readOnly=true) public Map<String,Object> task(String email,Long id,Long taskId) {
        memberTeam(id,accounts.current(email)); return Views.task(tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing));
    }
    public void saveTask(String email,Long id,Long taskId,Forms.TaskForm f) {
        Team t=writableTeam(id,accounts.current(email)); TeamTask task=taskId==null?new TeamTask():tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);
        AppUser assignee=null;
        if(f.assigneeId()!=null) assignee=members.findByTeamIdAndUserId(id,f.assigneeId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"담당자는 현재 팀원만 선택할 수 있습니다.")).getUser();
        task.setTeam(t); task.setAssignee(assignee); task.setTitle(f.title().trim()); task.setDueDate(f.dueDate()); task.setPriority(f.priority()); task.setStatus(f.status()); tasks.saveAndFlush(task);activity.save(new TeamActivity(t,task,accounts.current(email).getName(),"UPDATED","작업 저장 · "+task.getStatus().getLabel()+" · 담당 "+(assignee==null?"미배정":assignee.getName()),clock.instant()));
    }
    public void deleteTask(String email,Long id,Long taskId) { writableTeam(id,accounts.current(email)); var task=tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);activity.save(new TeamActivity(task.getTeam(),task,accounts.current(email).getName(),"DELETED","작업 삭제",clock.instant()));tasks.delete(task); }
    public void status(String email,Long id,Long taskId,Progress status){Team t=writableTeam(id,accounts.current(email));var task=tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);if(task.getStatus()==status)return;task.setStatus(status);activity.save(new TeamActivity(t,task,accounts.current(email).getName(),"STATUS","상태 변경 · "+status.getLabel(),clock.instant()));}
    public void comment(String email,Long id,Long taskId,String body){Team t=writableTeam(id,accounts.current(email));var task=tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);if(body==null||body.isBlank()||body.length()>2000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"댓글은 1~2000자로 입력해 주세요.");activity.save(new TeamActivity(t,task,accounts.current(email).getName(),"COMMENT",body.trim(),clock.instant()));}
    @Transactional(readOnly=true) public List<Map<String,Object>> availability(String email,Long id,java.time.LocalDate date){memberTeam(id,accounts.current(email));return study.availabilityFor(members.findByTeamIdOrderByIdAsc(id).stream().map(m->m.getUser().getId()).toList(),date);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> dashboardTasks(String email,java.time.LocalDate today) {
        Long userId=accounts.current(email).getId();
        return tasks.findByAssigneeIdOrderByDueDateAsc(userId).stream()
            .filter(task -> task.getStatus()!=Progress.DONE && !task.getDueDate().isAfter(today)
                && members.existsByTeamIdAndUserId(task.getTeam().getId(),userId))
            .map(task -> Views.map("title",task.getTitle(),"url","/teams/"+task.getTeam().getId())).toList();
    }
}
