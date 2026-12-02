package kr.ac.unilife;

import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:enhancements;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.operations.admin-ids=1"})
@AutoConfigureMockMvc
class EnhancementTest {
 @Autowired MockMvc mvc; @Autowired AccountService accounts; @Autowired PlannerService planner; @Autowired TeamService teams; @Autowired JdbcTemplate db; @Autowired Clock clock; @Autowired StudyPlanService study;
 String a,b; Long team;
 @BeforeEach void setup(){if(!db.queryForObject("select count(*) from app_user where email='ops@example.com'",Integer.class).equals(1))accounts.register(new Forms.Register("ops@example.com","EnhancementTest42!","운영자"));String id=UUID.randomUUID().toString();a="a"+id+"@example.com";b="b"+id+"@example.com";accounts.register(new Forms.Register(a,"EnhancementTest42!","학습자"));accounts.register(new Forms.Register(b,"EnhancementTest42!","팀원"));team=teams.create(a,new Forms.TeamForm("협업 검증",LocalDate.now(clock).plusDays(10),""));}
 @Test void newPagesAreAuthenticatedAndRenderWithEmptyState()throws Exception{
  for(String path:List.of("/study-plan","/academic-changes","/preferences")){mvc.perform(get(path)).andExpect(status().is3xxRedirection());mvc.perform(get(path).with(user(a))).andExpect(status().isOk());}
  mvc.perform(get("/").with(user(a))).andExpect(content().string(containsString("오늘의 브리핑")));
 }
 @Test void studySessionsValidateConflictsOwnershipAndCsrf()throws Exception{
  LocalDate date=LocalDate.now(clock).plusDays(1);int day=date.getDayOfWeek().getValue();
  planner.saveCourse(a,null,new Forms.CourseForm("수업",day,LocalTime.of(9,0),LocalTime.of(10,0),""));
  mvc.perform(post("/study-plan").with(user(a)).with(csrf()).param("title","충돌").param("startsAt",date+"T09:30").param("endsAt",date+"T10:30")).andExpect(status().isBadRequest());
  mvc.perform(post("/study-plan").with(user(a)).with(csrf()).param("title","안전한 학습").param("startsAt",date+"T10:00").param("endsAt",date+"T11:00")).andExpect(status().is3xxRedirection());
  Long id=db.queryForObject("select id from study_session where owner_id=?",Long.class,accounts.current(a).getId());
  mvc.perform(post("/study-plan/"+id+"/done").with(user(b)).with(csrf())).andExpect(status().isNotFound());
  mvc.perform(post("/study-plan/"+id+"/done").with(user(a))).andExpect(status().isForbidden());
  mvc.perform(post("/study-plan/"+id+"/done").with(user(a)).with(csrf()).param("done","true")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/study-plan").with(user(b))).andExpect(content().string(not(containsString("안전한 학습"))));
 }
 @Test void automaticPlanSplitsAndIsAtomicAndPreservesSessionsOnItemDeletion()throws Exception{
  planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"보고서",LocalDateTime.now(clock).plusDays(6),Priority.HIGH,Progress.PLANNED,null,""));
  Long item=((Number)planner.items(a,null).getFirst().get("id")).longValue();
  mvc.perform(post("/study-plan/generate").with(user(b)).with(csrf()).param("itemId",item.toString()).param("minutes","30").param("parts","3")).andExpect(status().isNotFound());
  mvc.perform(post("/study-plan/generate").with(user(a)).with(csrf()).param("itemId",item.toString()).param("minutes","30").param("parts","3")).andExpect(status().is3xxRedirection());
  assertThat(db.queryForObject("select count(*) from study_session where item_id=?",Integer.class,item)).isEqualTo(3);
  mvc.perform(post("/study-plan/generate").with(user(a)).with(csrf()).param("itemId",item.toString()).param("minutes","30").param("parts","3")).andExpect(status().isBadRequest());
  planner.deleteItem(a,item);assertThat(db.queryForObject("select count(*) from study_session where owner_id=? and item_id is null",Integer.class,accounts.current(a).getId())).isEqualTo(3);
 }
 @Test void preferencesPersistPerAccountAndLeadDaysDriveNotifications()throws Exception{
  planner.saveItem(a,null,new Forms.ItemForm(Kind.EXAM,"일주일 뒤 시험",LocalDateTime.now(clock).plusDays(5),Priority.HIGH,Progress.PLANNED,null,""));
  mvc.perform(get("/notifications/feed").with(user(a))).andExpect(jsonPath("$.unread").value(0));
  mvc.perform(post("/preferences").with(user(a)).with(csrf()).param("leadDays","7").param("widgets","courses","study").param("deadlineNotices","true")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/notifications/feed").with(user(a))).andExpect(jsonPath("$.unread").value(1));
  mvc.perform(get("/preferences").with(user(b))).andExpect(content().string(containsString("value=\"3\" selected")));
  mvc.perform(post("/preferences").with(user(a)).with(csrf()).param("leadDays","100")).andExpect(status().isBadRequest());
 }
 @Test void teamBoardCommentsAndStatusRequireMembership()throws Exception{
  teams.saveTask(a,team,null,new Forms.TaskForm("칸반 작업",LocalDate.now(clock).plusDays(1),Priority.HIGH,Progress.PLANNED,null));
  Long task=((Number)((List<Map<String,Object>>)teams.detail(a,team).get("tasks")).getFirst().get("id")).longValue();
  mvc.perform(post("/teams/"+team+"/tasks/"+task+"/status").with(user(b)).with(csrf()).param("status","DONE")).andExpect(status().isNotFound());
  mvc.perform(post("/teams/"+team+"/tasks/"+task+"/comments").with(user(b)).with(csrf()).param("body","외부인")).andExpect(status().isNotFound());
  teams.join(b,(String)teams.detail(a,team).get("inviteCode"));
  mvc.perform(post("/teams/"+team+"/tasks/"+task+"/status").with(user(b)).with(csrf()).param("status","IN_PROGRESS")).andExpect(status().is3xxRedirection());
  mvc.perform(post("/teams/"+team+"/tasks/"+task+"/comments").with(user(b)).with(csrf()).param("body","<script>comment</script>")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/teams/"+team).with(user(a))).andExpect(content().string(containsString("칸반 보드"))).andExpect(content().string(containsString("&lt;script&gt;comment&lt;/script&gt;")));
  teams.remove(a,team,accounts.current(b).getId());mvc.perform(get("/teams/"+team+"/availability").with(user(b))).andExpect(status().isNotFound());
  teams.delete(a,team);assertThat(db.queryForObject("select count(*) from team_activity where team_id=?",Integer.class,team)).isZero();
 }
 @Test void notificationFiltersRejectInvalidAndShowOnlyChosenTypes()throws Exception{
  mvc.perform(get("/notifications").with(user(a)).param("type","bogus")).andExpect(status().isBadRequest());
  mvc.perform(get("/notifications").with(user(a)).param("type","academic").param("unread","true")).andExpect(status().isOk());
 }
 @Test void operationsIsExplicitAllowlistOnly()throws Exception{
  mvc.perform(get("/operations").with(user(a))).andExpect(status().isForbidden());
  if(!db.queryForObject("select count(*) from app_user where email='ops@example.com'",Integer.class).equals(1))accounts.register(new Forms.Register("ops@example.com","EnhancementTest42!","운영자"));
  mvc.perform(get("/operations").with(user("ops@example.com"))).andExpect(status().isOk()).andExpect(content().string(containsString("데이터베이스 연결 정상"))).andExpect(content().string(not(containsString("jdbc:h2"))));
 }
 @Test void insufficientAutomaticWindowRollsBackAllParts()throws Exception{
  var deadline=LocalDateTime.now(clock).toLocalDate().plusDays(1).atTime(9,30);
  planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"원자성",deadline,Priority.HIGH,Progress.PLANNED,null,""));Long item=((Number)planner.items(a,null).getFirst().get("id")).longValue();
  // Block today's study window so tomorrow has only one half-hour before the deadline.
  planner.saveCourse(a,null,new Forms.CourseForm("오늘 수업",LocalDate.now(clock).getDayOfWeek().getValue(),LocalTime.of(0,0),LocalTime.of(23,59),""));
  mvc.perform(post("/study-plan/generate").with(user(a)).with(csrf()).param("itemId",item.toString()).param("minutes","30").param("parts","2")).andExpect(status().isBadRequest());
  assertThat(db.queryForObject("select count(*) from study_session where owner_id=?",Integer.class,accounts.current(a).getId())).isZero();
 }
 @Test void studyCalendarUsesKstAndDoesNotLeakToAnotherAccount()throws Exception{
  LocalDate date=LocalDate.now(clock).plusDays(1);
  mvc.perform(post("/study-plan").with(user(a)).with(csrf()).param("title","비공개 학습").param("startsAt",date+"T10:00").param("endsAt",date+"T11:00")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/api/calendar/events").with(user(a)).param("start",date.toString()).param("end",date.plusDays(1).toString()).param("filter","study")).andExpect(jsonPath("$[0].start").value(date+"T10:00+09:00")).andExpect(jsonPath("$[0].end").value(date+"T11:00+09:00"));
  mvc.perform(get("/api/calendar/events").with(user(b)).param("start",date.toString()).param("end",date.plusDays(1).toString()).param("filter","study")).andExpect(jsonPath("$").isEmpty());
 }
 @Test void concurrentStudyWritesCannotDoubleBook()throws Exception{
  var start=LocalDate.now(clock).plusDays(2).atTime(12,0);var ready=new java.util.concurrent.CountDownLatch(1);
  try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
   java.util.concurrent.Callable<Boolean> save=()->{ready.await();try{study.save(a,null,new StudyPlanService.Form("동시 예약",start,start.plusHours(1),null));return true;}catch(org.springframework.web.server.ResponseStatusException ex){assertThat(ex.getStatusCode().value()).isEqualTo(400);return false;}};
   var first=pool.submit(save);var second=pool.submit(save);ready.countDown();assertThat(List.of(first.get(5,java.util.concurrent.TimeUnit.SECONDS),second.get(5,java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder(true,false);
  }
 }
}
