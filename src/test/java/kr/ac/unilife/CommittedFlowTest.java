package kr.ac.unilife;

import java.time.*;
import java.util.concurrent.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:committed;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class CommittedFlowTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired TeamService teams;
    @Autowired JdbcTemplate db;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired jakarta.persistence.EntityManager entityManager;
    @Test void independentHttpRequestsCommitAndRenderWithoutAnOpenPersistenceContext() throws Exception {
        String email="committed@example.com";
        mvc.perform(post("/register").with(csrf()).param("email",email).param("name","독립 요청").param("password","TestOnlyPass42!"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/profile").with(user(email)).with(csrf()).param("name","저장한 이름")).andExpect(status().is3xxRedirection());
        assertThat(db.queryForObject("select name from app_user where email=?",String.class,email)).isEqualTo("저장한 이름");
        mvc.perform(post("/items").with(user(email)).with(csrf()).param("kind","TODO").param("title","독립 요청 할 일").param("dueAt","2026-12-10T12:00").param("priority","HIGH").param("status","PLANNED"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/items").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("독립 요청 할 일")));
        mvc.perform(post("/courses").with(user(email)).with(csrf()).param("title","실제 저장 수업").param("dayOfWeek","1").param("startsAt","09:00").param("endsAt","10:00"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/courses").with(user(email)).with(csrf()).param("title","겹치는 수업").param("dayOfWeek","1").param("startsAt","09:30").param("endsAt","10:30"))
            .andExpect(status().isBadRequest());
        assertThat(db.queryForObject("select count(*) from course",Integer.class)).isEqualTo(1);
        Long t=teams.create(email,new Forms.TeamForm("독립 팀",LocalDate.of(2026,12,20),""));
        // Force IDs to differ so an accidental parent-context id cannot pass.
        teams.saveTask(email,t,null,new Forms.TaskForm("첫 작업",LocalDate.of(2026,12,10),Priority.NORMAL,Progress.PLANNED,null));
        teams.saveTask(email,t,null,new Forms.TaskForm("두 번째 작업",LocalDate.of(2026,12,11),Priority.HIGH,Progress.IN_PROGRESS,null));
        Long task=db.queryForObject("select max(id) from team_task where team_id=?",Long.class,t);
        mvc.perform(get("/teams/"+t).with(user(email))).andExpect(status().isOk())
            .andExpect(content().string(containsString("/teams/"+t+"/tasks/"+task+"/edit")))
            .andExpect(content().string(containsString("/teams/"+t+"/tasks/"+task+"/delete")));
        mvc.perform(get("/teams/"+t+"/tasks/"+task+"/edit").with(user(email))).andExpect(status().isOk());
    }
    @Test void concurrentMemberRemovalAndAssignmentCannotLeaveDepartedAssignee() throws Exception {
        String owner="race-owner@example.com", member="race-member@example.com";
        accounts.register(new Forms.Register(owner,"TestOnlyPass42!","팀장"));
        accounts.register(new Forms.Register(member,"TestOnlyPass42!","팀원"));
        Long t=teams.create(owner,new Forms.TeamForm("동시 작업 팀",LocalDate.of(2026,12,20),""));
        String code=db.queryForObject("select invite_code from team where id=?",String.class,t);
        teams.join(member,code);
        Long memberId=db.queryForObject("select id from app_user where email=?",Long.class,member);
        CountDownLatch removed=new CountDownLatch(1), commit=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<?> removal=pool.submit(() -> new TransactionTemplate(transactionManager).execute(status -> {
                teams.remove(owner,t,memberId); entityManager.flush(); removed.countDown();
                try { if(!commit.await(4,TimeUnit.SECONDS)) throw new IllegalStateException("commit latch timeout"); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
                return null;
            }));
            assertThat(removed.await(3,TimeUnit.SECONDS)).isTrue();
            Future<Throwable> assignment=pool.submit(() -> {
                try { teams.saveTask(owner,t,null,new Forms.TaskForm("경쟁 작업",LocalDate.of(2026,12,10),Priority.NORMAL,Progress.PLANNED,memberId)); return null; }
                catch(Throwable e) { return e; }
            });
            try { assignment.get(500,TimeUnit.MILLISECONDS); } catch(TimeoutException expected) { /* A shared team lock waits for removal to commit. */ }
            finally { commit.countDown(); }
            removal.get(5,TimeUnit.SECONDS);
            Throwable result=assignment.get(5,TimeUnit.SECONDS);
            assertThat(result).isInstanceOf(ResponseStatusException.class);
            assertThat(((ResponseStatusException)result).getStatusCode().value()).isEqualTo(400);
            assertThat(db.queryForObject("select count(*) from team_task where team_id=? and assignee_id=?",Integer.class,t,memberId)).isZero();
        } finally { commit.countDown(); pool.shutdownNow(); }
    }
}
