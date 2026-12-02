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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:late;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class LateFeaturesTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired TeamService teams;
    @Autowired PlannerService planner;
    @Autowired JdbcTemplate db;
    @Autowired ChatService chatService;
    String a,b,c;
    Long team;
    @BeforeEach void setup() {
        String run=UUID.randomUUID().toString(); a="a-"+run+"@example.com"; b="b-"+run+"@example.com"; c="c-"+run+"@example.com";
        accounts.register(new Forms.Register(a,"LocalTestPass42!","팀장")); accounts.register(new Forms.Register(b,"LocalTestPass42!","팀원")); accounts.register(new Forms.Register(c,"LocalTestPass42!","외부인"));
        team=teams.create(a,new Forms.TeamForm("후순위 기능 팀",LocalDate.now().plusDays(10),""));
        teams.join(b,(String)teams.detail(a,team).get("inviteCode"));
    }
    @Test void deadlineNotificationsBelongToOwnerAndReadIsIdempotent() throws Exception {
        planner.saveItem(a,null,new Forms.ItemForm(Kind.TODO,"오늘 할 일",LocalDateTime.now().plusHours(1),Priority.HIGH,Progress.PLANNED,null,""));
        mvc.perform(get("/notifications").with(user(a))).andExpect(status().isOk()).andExpect(content().string(containsString("오늘 할 일")));
        mvc.perform(get("/notifications").with(user(b))).andExpect(status().isOk()).andExpect(content().string(not(containsString("오늘 할 일"))));
        var page=mvc.perform(get("/notifications/feed").with(user(a))).andExpect(status().isOk()).andExpect(jsonPath("$.unread").value(1)).andReturn();
        var mapper=new com.fasterxml.jackson.databind.ObjectMapper(); String key=mapper.readTree(page.getResponse().getContentAsString()).path("notifications").get(0).path("key").asText();
        mvc.perform(post("/notifications/read").with(user(b)).with(csrf()).param("key",key)).andExpect(status().isNotFound());
        for(int i=0;i<2;i++) mvc.perform(post("/notifications/read").with(user(a)).with(csrf()).param("key",key)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/notifications/feed").with(user(a))).andExpect(jsonPath("$.unread").value(0));
    }
    @Test void completedAndDistantItemsDoNotNotifyButAssignedTasksDo() throws Exception {
        planner.saveItem(a,null,new Forms.ItemForm(Kind.EXAM,"끝난 시험",LocalDateTime.now().minusDays(1),Priority.HIGH,Progress.DONE,null,""));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"먼 과제",LocalDateTime.now().plusDays(10),Priority.NORMAL,Progress.PLANNED,null,""));
        teams.saveTask(a,team,null,new Forms.TaskForm("새로 배정한 작업",LocalDate.now().plusDays(7),Priority.HIGH,Progress.PLANNED,accounts.current(b).getId()));
        mvc.perform(get("/notifications/feed").with(user(a))).andExpect(jsonPath("$.unread").value(0));
        mvc.perform(get("/notifications/feed").with(user(b))).andExpect(jsonPath("$.unread").value(1)).andExpect(jsonPath("$.notifications[0].title").value("새로 배정한 작업"));
        mvc.perform(post("/notifications/read-all").with(user(b)).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(get("/notifications/feed").with(user(b))).andExpect(jsonPath("$.unread").value(0));
        teams.remove(a,team,accounts.current(b).getId());
        mvc.perform(get("/notifications/feed").with(user(b))).andExpect(jsonPath("$.notifications").isEmpty());
    }
    @Test void chatPersistsTextAndOnlyCurrentTeamMembersCanReadOrSend() throws Exception {
        mvc.perform(get("/teams/"+team+"/chat").with(user(a))).andExpect(status().isOk());
        mvc.perform(post("/teams/"+team+"/messages").with(user(a)).with(csrf()).contentType("application/json").content("{\"body\":\"<script>hello</script> 팀 회의\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.body").value("<script>hello</script> 팀 회의"));
        mvc.perform(get("/teams/"+team+"/messages").with(user(b))).andExpect(status().isOk()).andExpect(jsonPath("$[0].senderName").value("팀장"));
        mvc.perform(get("/teams/"+team+"/chat").with(user(b))).andExpect(content().string(containsString("&lt;script&gt;hello&lt;/script&gt;")));
        mvc.perform(get("/teams/"+team+"/messages").with(user(c))).andExpect(status().isNotFound());
        mvc.perform(post("/teams/"+team+"/messages").with(user(c)).with(csrf()).contentType("application/json").content("{\"body\":\"차단\"}"))
            .andExpect(status().isNotFound());
        teams.remove(a,team,accounts.current(b).getId());
        mvc.perform(get("/teams/"+team+"/chat").with(user(b))).andExpect(status().isNotFound());
        mvc.perform(post("/teams/"+team+"/messages").with(user(b)).with(csrf()).contentType("application/json").content("{\"body\":\"탈퇴 후\"}"))
            .andExpect(status().isNotFound());
    }
    @Test void chatRejectsBlankOversizedAndMissingCsrfAndCleansUpWithTeam() throws Exception {
        for(String body:new String[]{" ","x".repeat(2001)})
            mvc.perform(post("/teams/"+team+"/messages").with(user(a)).with(csrf()).contentType("application/json").content(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(Map.of("body",body))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/teams/"+team+"/messages").with(user(a)).contentType("application/json").content("{\"body\":\"csrf\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/teams/"+team+"/chat").with(user(a)).with(csrf()).param("body","일반 폼 메시지")).andExpect(status().is3xxRedirection());
        teams.delete(a,team);
        assertThat(db.queryForObject("select count(*) from chat_message where team_id=?",Integer.class,team)).isZero();
    }
    @Test void chatHistoryCursorSeparatesNewMessagesAndRejectsInvalidCursors() throws Exception {
        for(int i=0;i<3;i++) mvc.perform(post("/teams/"+team+"/messages").with(user(a)).with(csrf()).contentType("application/json").content("{\"body\":\"메시지 "+i+"\"}")).andExpect(status().isCreated());
        Long first=db.queryForObject("select min(id) from chat_message where team_id=?",Long.class,team);
        mvc.perform(get("/teams/"+team+"/messages").param("after",first.toString()).with(user(b))).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/teams/"+team+"/messages").param("after","-1").with(user(a))).andExpect(status().isBadRequest());
    }
    @Test void sseRequiresMembershipAndStopsAfterLogout() throws Exception {
        mvc.perform(get("/teams/"+team+"/events").with(user(c))).andExpect(status().isNotFound());
        var login=mvc.perform(post("/login").with(csrf()).param("username",a).param("password","LocalTestPass42!")).andReturn();
        var session=(MockHttpSession)login.getRequest().getSession(false);
        var stream=mvc.perform(get("/teams/"+team+"/events").session(session)).andExpect(request().asyncStarted()).andReturn();
        assertThat(stream.getResponse().getContentAsString()).contains("event:ready");
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(status().is3xxRedirection());
        stream.getAsyncResult(4000);
    }
    @Test void recommendationsPageRequiresLoginAndWorksWithoutAnyExternalKey() throws Exception {
        mvc.perform(get("/recommendations")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/recommendations").with(user(a))).andExpect(status().isOk()).andExpect(content().string(containsString("로컬 AI")));
        mvc.perform(post("/recommendations").with(user(a))).andExpect(status().isForbidden());
        // No unfinished work: do not call a model or invent recommendations.
        mvc.perform(post("/recommendations").with(user(a)).with(csrf())).andExpect(status().isOk()).andExpect(content().string(containsString("추천할 미완료 일정이 없어요")));
    }
    @Test void completedEmitterDuringRevocationCannotEscapePollingBoundary() throws Exception {
        ChatStreams streams=new ChatStreams(chatService);
        var timerField=ChatStreams.class.getDeclaredField("timer"); timerField.setAccessible(true);
        ((java.util.concurrent.ScheduledExecutorService)timerField.get(streams)).shutdownNow();
        MockHttpSession session=new MockHttpSession();
        var security=new org.springframework.security.core.context.SecurityContextImpl(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(b,"unused",java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))));
        session.setAttribute("SPRING_SECURITY_CONTEXT",security);
        var emitter=streams.open(b,team,session,0);
        emitter.complete(); // Complete before MVC has attached completion callbacks.
        teams.remove(a,team,accounts.current(b).getId());
        var poll=ChatStreams.class.getDeclaredMethod("poll"); poll.setAccessible(true);
        org.assertj.core.api.Assertions.assertThatCode(() -> poll.invoke(streams)).doesNotThrowAnyException();
    }

}
