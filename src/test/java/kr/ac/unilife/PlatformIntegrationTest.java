package kr.ac.unilife;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:platform;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class PlatformIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired jakarta.persistence.EntityManager entityManager;
    @Autowired PasswordEncoder encoder;
    static final String A="alice@example.com", B="bob@example.com", C="carol@example.com";
    @BeforeEach void users() throws Exception { register(A,"앨리스"); register(B,"보람"); register(C,"가람"); }
    void register(String email,String name) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("email",email).param("name",name).param("password","StudentPass42!"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?registered"));
    }
    MockHttpServletRequestBuilder as(String path,String email) { return post(path).with(user(email)).with(csrf()); }
    <T> T sql(String query,Class<T> type,Object... args) {
        // MockMvc joins the test transaction; flush before observing writes through JDBC.
        entityManager.flush();
        return db.queryForObject(query,type,args);
    }
    long id(String table) { return sql("select max(id) from "+table,Long.class); }
    long userId(String email) { return sql("select id from app_user where email=?",Long.class,email); }
    long course() throws Exception {
        mvc.perform(as("/courses",A).param("title","자료구조").param("dayOfWeek","1").param("startsAt","09:00").param("endsAt","10:30").param("location","공학관 201"))
            .andExpect(status().is3xxRedirection()); return id("course");
    }
    long item(String kind) throws Exception {
        mvc.perform(as("/items",A).param("kind",kind).param("title","중간 보고서").param("dueAt","2026-12-10T18:00").param("priority","HIGH").param("status","PLANNED").param("notes","첫 번째 초안"))
            .andExpect(status().is3xxRedirection()); return id("work_item");
    }
    long team() throws Exception {
        mvc.perform(as("/teams",A).param("name","캠퍼스 연구팀").param("description","웹 프로젝트").param("deadline","2026-12-20"))
            .andExpect(status().is3xxRedirection()); return id("team");
    }
    void join(long team,String email) throws Exception {
        String code=sql("select invite_code from team where id=?",String.class,team);
        mvc.perform(as("/teams/join",email).param("code",code)).andExpect(status().is3xxRedirection());
    }
    long task(long team,Long assignee) throws Exception {
        var req=as("/teams/"+team+"/tasks",A).param("title","API 구현").param("dueDate","2026-12-15").param("priority","HIGH").param("status","PLANNED");
        if(assignee!=null) req.param("assigneeId",assignee.toString());
        mvc.perform(req).andExpect(status().is3xxRedirection()); return id("team_task");
    }
    @Test void passwordsAreHashedAndRealSessionLoginWorks() throws Exception {
        String hash=sql("select password_hash from app_user where email=?",String.class,A);
        assertThat(hash).isNotEqualTo("StudentPass42!"); assertThat(encoder.matches("StudentPass42!",hash)).isTrue();
        var result=mvc.perform(post("/login").with(csrf()).param("username","ALICE@EXAMPLE.COM").param("password","StudentPass42!"))
            .andExpect(redirectedUrl("/")).andReturn();
        var session=(org.springframework.mock.web.MockHttpSession)result.getRequest().getSession(false);
        mvc.perform(get("/").session(session)).andExpect(status().isOk()).andExpect(content().string(containsString("앨리스")));
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        mvc.perform(post("/login").with(csrf()).param("username",A).param("password","wrong")).andExpect(redirectedUrl("/login?error"));
    }
    @Test void duplicateEmailIsNormalizedAndRejected() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("email"," ALICE@EXAMPLE.COM ").param("name","다른 사람").param("password","StudentPass42!"))
            .andExpect(status().isBadRequest());
        assertThat(sql("select count(*) from app_user",Integer.class)).isEqualTo(3);
    }
    @Test void invalidRegistrationAndCsrfAreRejected() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("email","broken").param("name","").param("password","123"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/register").param("email","x@example.com")).andExpect(status().isForbidden());
        mvc.perform(post("/courses").with(user(A))).andExpect(status().isForbidden());
        mvc.perform(get("/courses")).andExpect(status().is3xxRedirection());
    }
    @Test void profileUpdatesOnlyCurrentUser() throws Exception {
        mvc.perform(as("/profile",A).param("name","새 이름")).andExpect(redirectedUrl("/profile?saved"));
        assertThat(sql("select name from app_user where email=?",String.class,A)).isEqualTo("새 이름");
        assertThat(sql("select name from app_user where email=?",String.class,B)).isEqualTo("보람");
        mvc.perform(get("/profile").with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("새 이름")));
    }
    @Test void courseCrudAndWeeklyTimetableRender() throws Exception {
        long id=course();
        mvc.perform(get("/courses").with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("자료구조")));
        mvc.perform(get("/courses/"+id+"/edit").with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("09:00")));
        mvc.perform(as("/courses/"+id,A).param("title","알고리즘").param("dayOfWeek","2").param("startsAt","11:00").param("endsAt","12:00").param("location","온라인"))
            .andExpect(redirectedUrl("/courses"));
        assertThat(sql("select title from course where id=?",String.class,id)).isEqualTo("알고리즘");
        mvc.perform(as("/courses/"+id+"/delete",A)).andExpect(redirectedUrl("/courses"));
        assertThat(sql("select count(*) from course",Integer.class)).isZero();
    }
    @Test void invalidCourseTimesAndOverlapAreRejected() throws Exception {
        course();
        mvc.perform(as("/courses",A).param("title","충돌 수업").param("dayOfWeek","1").param("startsAt","10:00").param("endsAt","11:00").param("location",""))
            .andExpect(status().isBadRequest());
        mvc.perform(as("/courses",A).param("title","시간 오류").param("dayOfWeek","1").param("startsAt","12:00").param("endsAt","11:00").param("location",""))
            .andExpect(status().isBadRequest());
    }
    @Test void courseOwnershipAndLinkedItemSurviveCourseDeletion() throws Exception {
        long c=course();
        mvc.perform(get("/courses/"+c+"/edit").with(user(B))).andExpect(status().isNotFound());
        mvc.perform(as("/courses/"+c+"/delete",B)).andExpect(status().isNotFound());
        mvc.perform(as("/items",A).param("kind","ASSIGNMENT").param("title","연결 과제").param("courseId",Long.toString(c)).param("dueAt","2026-12-10T18:00").param("priority","NORMAL").param("status","PLANNED"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(as("/courses/"+c+"/delete",A)).andExpect(status().is3xxRedirection());
        assertThat(sql("select count(*) from work_item where course_id is null",Integer.class)).isEqualTo(1);
    }
    @Test void allItemKindsCreateUpdateDeleteAndFilter() throws Exception {
        for(String kind:new String[]{"ASSIGNMENT","TODO","EXAM","EVENT"}) {
            long id=item(kind);
            mvc.perform(get("/items").param("kind",kind).with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("중간 보고서")));
            mvc.perform(get("/items/"+id+"/edit").with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("첫 번째 초안")));
            mvc.perform(as("/items/"+id,A).param("kind",kind).param("title","수정 완료").param("dueAt","2026-12-11T18:00").param("priority","LOW").param("status","DONE").param("notes","수정"))
                .andExpect(status().is3xxRedirection());
            assertThat(sql("select status from work_item where id=?",String.class,id)).isEqualTo("DONE");
            mvc.perform(as("/items/"+id+"/delete",A)).andExpect(status().is3xxRedirection());
        }
        assertThat(sql("select count(*) from work_item",Integer.class)).isZero();
    }
    @Test void itemOwnershipAndForeignCourseAreEnforced() throws Exception {
        long c=course(), i=item("TODO");
        mvc.perform(get("/items/"+i+"/edit").with(user(B))).andExpect(status().isNotFound());
        mvc.perform(as("/items/"+i+"/delete",B)).andExpect(status().isNotFound());
        mvc.perform(as("/items",B).param("kind","ASSIGNMENT").param("title","외부 수업").param("courseId",Long.toString(c)).param("dueAt","2026-12-10T18:00").param("priority","NORMAL").param("status","PLANNED"))
            .andExpect(status().isNotFound());
        mvc.perform(get("/items").with(user(B))).andExpect(content().string(not(containsString("중간 보고서"))));
    }
    @Test void malformedItemInputReturns400WithoutWrites() throws Exception {
        mvc.perform(as("/items",A).param("kind","UNKNOWN").param("title","").param("dueAt","not-a-date").param("priority","HIGH").param("status","DONE"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/items").param("kind","UNKNOWN").with(user(A))).andExpect(status().isBadRequest());
        assertThat(sql("select count(*) from work_item",Integer.class)).isZero();
    }
    @Test void dashboardEscapesUserContentAndDoesNotLeakOtherUsers() throws Exception {
        item("ASSIGNMENT"); item("EXAM"); item("TODO"); course(); team();
        mvc.perform(as("/profile",A).param("name","<script>alert(1)</script>")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/").with(user(A))).andExpect(status().isOk()).andExpect(content().string(containsString("&lt;script&gt;")))
            .andExpect(content().string(containsString("캠퍼스 연구팀")));
        mvc.perform(get("/").with(user(B))).andExpect(content().string(not(containsString("캠퍼스 연구팀"))));
    }
    @Test void teamCreationJoinAndDuplicateJoinAreIdempotent() throws Exception {
        long t=team(); join(t,B); join(t,B);
        assertThat(sql("select count(*) from team_member where team_id=?",Integer.class,t)).isEqualTo(2);
        mvc.perform(get("/teams/"+t).with(user(B))).andExpect(status().isOk()).andExpect(content().string(containsString("캠퍼스 연구팀")));
        mvc.perform(as("/teams/join",C).param("code","INVALID")).andExpect(status().isBadRequest());
    }
    @Test void outsiderCannotReadOrMutateTeam() throws Exception {
        long t=team(), task=task(t,null);
        mvc.perform(get("/teams/"+t).with(user(B))).andExpect(status().isNotFound());
        mvc.perform(as("/teams/"+t+"/tasks/"+task+"/delete",B)).andExpect(status().isNotFound());
        mvc.perform(as("/teams/"+t+"/tasks",B).param("title","침입").param("dueDate","2026-12-15").param("priority","NORMAL").param("status","PLANNED"))
            .andExpect(status().isNotFound());
    }
    @Test void onlyOwnerCanManageTeamAndRemoveMembers() throws Exception {
        long t=team(); join(t,B);
        mvc.perform(as("/teams/"+t,B).param("name","이름 변경").param("deadline","2026-12-20").param("description",""))
            .andExpect(status().isForbidden());
        mvc.perform(as("/teams/"+t+"/members/"+userId(A)+"/remove",B)).andExpect(status().isForbidden());
        mvc.perform(as("/teams/"+t+"/members/"+userId(A)+"/remove",A)).andExpect(status().isBadRequest());
        mvc.perform(as("/teams/"+t,A).param("name","새 팀명").param("deadline","2026-12-25").param("description","변경"))
            .andExpect(status().is3xxRedirection());
        assertThat(sql("select name from team where id=?",String.class,t)).isEqualTo("새 팀명");
    }
    @Test void taskCrudRejectsNonMemberAssigneeAndHandlesRemoval() throws Exception {
        long t=team(); join(t,B); long task=task(t,userId(B));
        mvc.perform(get("/teams/"+t+"/tasks/"+task+"/edit").with(user(B))).andExpect(status().isOk());
        mvc.perform(as("/teams/"+t+"/tasks/"+task,B).param("title","완료한 API").param("dueDate","2026-12-16").param("priority","LOW").param("status","DONE").param("assigneeId",Long.toString(userId(B))))
            .andExpect(status().is3xxRedirection());
        assertThat(sql("select status from team_task where id=?",String.class,task)).isEqualTo("DONE");
        mvc.perform(as("/teams/"+t+"/tasks",A).param("title","잘못된 배정").param("dueDate","2026-12-16").param("priority","HIGH").param("status","PLANNED").param("assigneeId",Long.toString(userId(C))))
            .andExpect(status().isBadRequest());
        mvc.perform(as("/teams/"+t+"/members/"+userId(B)+"/remove",A)).andExpect(status().is3xxRedirection());
        assertThat(sql("select assignee_id from team_task where id=?",Long.class,task)).isNull();
        mvc.perform(get("/teams/"+t).with(user(B))).andExpect(status().isNotFound());
        mvc.perform(as("/teams/"+t+"/tasks/"+task+"/delete",A)).andExpect(status().is3xxRedirection());
        assertThat(sql("select count(*) from team_task",Integer.class)).isZero();
    }
    @Test void tasksCannotBeMovedAcrossTeamUrlsAndTeamDeletionCascades() throws Exception {
        long t=team(), task=task(t,null), another=team();
        mvc.perform(as("/teams/"+another+"/tasks/"+task+"/delete",A)).andExpect(status().isNotFound());
        mvc.perform(as("/teams/"+t+"/delete",A)).andExpect(redirectedUrl("/teams"));
        assertThat(sql("select count(*) from team_task where team_id=?",Integer.class,t)).isZero();
        assertThat(sql("select count(*) from team_member where team_id=?",Integer.class,t)).isZero();
    }
    @Test void memberCanLeaveButOwnerCannotOrphanTeam() throws Exception {
        long t=team(); join(t,B); long task=task(t,userId(B));
        mvc.perform(as("/teams/"+t+"/leave",A)).andExpect(status().isBadRequest());
        mvc.perform(as("/teams/"+t+"/leave",B)).andExpect(redirectedUrl("/teams"));
        assertThat(sql("select assignee_id from team_task where id=?",Long.class,task)).isNull();
    }
    @Test void everyScreenRendersForNewUser() throws Exception {
        for(String path:new String[]{"/", "/courses", "/courses/new", "/items", "/items/new?kind=EXAM", "/items?kind=TODO", "/teams", "/teams/new", "/profile"})
            mvc.perform(get(path).with(user(A))).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/html"));
        mvc.perform(get("/register")).andExpect(status().isOk());
    }
}
