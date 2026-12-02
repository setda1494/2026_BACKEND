package kr.ac.unilife.service;

import java.util.*;
import kr.ac.unilife.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly=true)
public class NotificationService {
    private final AccountService accounts;
    private final PlannerService planner;
    private final TaskRepository tasks;
    private final MemberRepository members;
    private final ReceiptRepository receipts;
    private final UserRepository users;private final PreferencesService preferences;private final StudyPlanService study;private final kr.ac.unilife.calendar.AcademicChangeService academic;private final java.time.Clock clock;
    public NotificationService(AccountService accounts,PlannerService planner,TaskRepository tasks,MemberRepository members,ReceiptRepository receipts,UserRepository users,PreferencesService preferences,StudyPlanService study,kr.ac.unilife.calendar.AcademicChangeService academic,java.time.Clock clock) {
        this.accounts=accounts; this.planner=planner; this.tasks=tasks; this.members=members; this.receipts=receipts; this.users=users;this.preferences=preferences;this.study=study;this.academic=academic;this.clock=clock;
    }
    public List<Map<String,Object>> list(String email) {
        AppUser user=accounts.current(email);
        Set<String> read=new HashSet<>(); receipts.findByUserId(user.getId()).forEach(r -> read.add(r.getEventKey()));
        List<Map<String,Object>> result=new ArrayList<>();var prefs=preferences.get(email);var now=java.time.LocalDateTime.now(clock);
        for(var item:planner.items(email,null)) {
            if(!prefs.isDeadlineNotices()||Boolean.TRUE.equals(item.get("done"))||java.time.LocalDateTime.parse(item.get("dueAt").toString()).isAfter(now.plusDays(prefs.getLeadDays())))continue;
            String key="item:"+item.get("id")+":"+item.get("dueAt");
            result.add(Views.map("type","deadline","key",key,"title",item.get("title"),"description",(Boolean.TRUE.equals(item.get("overdue"))?"기한이 지났어요 · ":prefs.getLeadDays()+"일 안에 마감이에요 · ")+item.get("dueLabel"),"url","/items/"+item.get("id")+"/edit","read",read.contains(key)));
        }
        for(TeamTask task:tasks.findByAssigneeIdOrderByDueDateAsc(user.getId())) {
            if(!prefs.isTeamNotices()||task.getStatus()==Progress.DONE||!members.existsByTeamIdAndUserId(task.getTeam().getId(),user.getId())) continue;
            String key="task:"+task.getId()+":"+task.getDueDate()+":"+task.getStatus();
            result.add(Views.map("type","team","key",key,"title",task.getTitle(),"description",task.getTeam().getName()+"에서 나에게 배정된 작업 · "+task.getDueDate(),"url","/teams/"+task.getTeam().getId(),"read",read.contains(key)));
        }
        if(prefs.isStudyNotices())for(var s:study.list(email)){var start=java.time.LocalDateTime.parse(s.get("startsAt").toString());if(Boolean.TRUE.equals(s.get("done"))||start.toLocalDate().isBefore(now.toLocalDate())||start.isAfter(now.plusDays(1)))continue;String key="study:"+s.get("id")+":"+s.get("startsAt");result.add(Views.map("type","study","key",key,"title",s.get("title"),"description","학습 시간 · "+s.get("startsAt"),"url","/study-plan","read",read.contains(key)));}
        if(prefs.isAcademicNotices())for(var change:academic.list(email)){String key="academic:"+change.get("id");result.add(Views.map("type","academic","key",key,"title",change.get("title"),"description","학사일정 "+change.get("label")+" · "+change.get("changedAt"),"url","/academic-changes","read",read.contains(key)));}
        return result;
    }
    public Map<String,Object> feed(String email) {
        var entries=list(email);
        return Views.map("unread",entries.stream().filter(e -> !Boolean.TRUE.equals(e.get("read"))).count(),"notifications",entries);
    }
    @Transactional public void markRead(String email,String key) {
        AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow();
        if(list(email).stream().noneMatch(n -> n.get("key").equals(key))) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"알림을 찾을 수 없습니다.");
        saveReceipt(user,key);
    }
    @Transactional public void markAllRead(String email) {
        AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow();
        for(var notice:list(email)) saveReceipt(user,notice.get("key").toString());
    }
    private void saveReceipt(AppUser user,String key) {
        if(receipts.existsByUserIdAndEventKey(user.getId(),key)) return;
        NotificationReceipt r=new NotificationReceipt(); r.setUser(user); r.setEventKey(key); receipts.saveAndFlush(r);
    }
}
