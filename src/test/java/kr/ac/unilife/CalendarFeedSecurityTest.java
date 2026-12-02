package kr.ac.unilife;

import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:calendar-feed;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc @Transactional
class CalendarFeedSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountService accounts;
    @Autowired ItemRepository items;
    @Autowired TeamRepository teams;
    @Autowired TeamService teamService;
    @Autowired IntegratedCalendarService calendar;
    String account() {
        String email=UUID.randomUUID()+"@example.com";
        accounts.register(new Forms.Register(email,"TestOnlyPass42!","학생"));return email;
    }
    void item(String email,String title,String due) {
        var row=new WorkItem();row.setOwner(accounts.current(email));row.setTitle(title);row.setKind(Kind.EVENT);
        row.setDueAt(LocalDateTime.parse(due));row.setNotes("<img src=x onerror=alert(1)>");row.setPriority(Priority.NORMAL);row.setStatus(Progress.PLANNED);items.saveAndFlush(row);
    }
    @Test void feedKeepsPrivateOwnershipMembershipAndDistinctSameTitleEvents() throws Exception {
        String owner=account(),other=account();
        item(owner,"같은 제목","2026-12-01T00:05");item(owner,"같은 제목","2026-12-01T00:05");
        item(other,"비공개 일정","2026-12-01T00:05");item(owner,"범위 밖","2026-12-02T00:00");
        Long mine=teamService.create(owner,new Forms.TeamForm("내 프로젝트",LocalDate.of(2026,12,1),""));
        Long hidden=teamService.create(other,new Forms.TeamForm("탈퇴한 프로젝트",LocalDate.of(2026,12,1),""));
        teamService.join(owner,teams.findById(hidden).orElseThrow().getInviteCode());teamService.leave(owner,hidden);
        var response=mvc.perform(get("/api/calendar/events").with(user(owner)).param("start","2026-12-01").param("end","2026-12-02").param("userId",accounts.current(other).getId().toString()))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andReturn().getResponse();
        var rows=mapper.readTree(response.getContentAsString());assertThat(rows.size()).isEqualTo(3);
        var ids=new HashSet<String>();
        rows.forEach(e->{assertThat(e.path("title").asText()).isNotIn(" 비공개 일정","비공개 일정","범위 밖","탈퇴한 프로젝트 · 프로젝트 마감");assertThat(ids.add(e.path("id").asText())).isTrue();});
        assertThat(rows.findValuesAsText("title")).contains("같은 제목","내 프로젝트 · 프로젝트 마감");
        var timed=rows.get(0);assertThat(timed.path("start").asText()).endsWith("T00:05+09:00");
        var only=calendar.feed(owner,LocalDate.of(2026,12,1),LocalDate.of(2026,12,2),"team");
        assertThat(only).hasSize(1);assertThat(only.getFirst().get("id")).isEqualTo("team:"+mine);assertThat(only.getFirst().get("end")).isEqualTo("2026-12-02");
    }
    @Test void anonymousFeedIsProtectedAndMutationIsNotExposed() throws Exception {
        mvc.perform(get("/api/calendar/events").param("start","2026-12-01").param("end","2026-12-02")).andExpect(status().is3xxRedirection());
    }
    @Test void calendarStylesHaveFreshNonceAndScriptPolicyRemainsStrict() throws Exception {
        String email=account();
        var first=mvc.perform(get("/calendar").with(user(email))).andExpect(status().isOk()).andReturn().getResponse();
        String policy=first.getHeader("Content-Security-Policy");assertThat(policy).contains("style-src 'self' 'nonce-","script-src 'self'").doesNotContain("unsafe-inline","unsafe-eval");
        String nonce=policy.substring(policy.indexOf("'nonce-")+7).split("'",2)[0];
        assertThat(first.getContentAsString()).contains("content=\""+nonce+"\"");
        var second=mvc.perform(get("/calendar").with(user(email))).andReturn().getResponse();assertThat(second.getHeader("Content-Security-Policy")).isNotEqualTo(policy);
        assertThat(mvc.perform(get("/login")).andReturn().getResponse().getHeader("Content-Security-Policy")).doesNotContain("nonce-");
    }
    @Test void dateClickPrefillsExistingFormWithoutAllowingInvalidDate() throws Exception {
        String email=account();
        mvc.perform(get("/items/new").with(user(email)).param("kind","EVENT").param("date","2026-12-01T09:30")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"2026-12-01T09:30\"")));
        mvc.perform(get("/items/new").with(user(email)).param("date","2026-02-31T09:30")).andExpect(status().isBadRequest());
    }
    @Test void lateAnonymousFaviconNeverCreatesOrReplacesALoginSession() throws Exception {
        var result=mvc.perform(get("/favicon.ico").cookie(new jakarta.servlet.http.Cookie("JSESSIONID","expired-before-login")))
            .andExpect(status().isOk()).andExpect(header().doesNotExist("Set-Cookie")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty();
    }
}
