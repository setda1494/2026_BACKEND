package kr.ac.unilife;

import java.util.*;
import java.util.regex.*;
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

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:recovery;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.recovery.rate-limit=1000"})
@AutoConfigureMockMvc
class AccountRecoveryTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired TeamService teams;
    @Autowired JdbcTemplate db;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean org.springframework.security.crypto.password.PasswordEncoder encoder;
    String email;
    @BeforeEach void setupUser() { email="recover-"+UUID.randomUUID()+"@example.com"; accounts.register(new Forms.Register(email,"OriginalPass42!","복구 사용자")); }
    MockHttpSession login(String password) throws Exception {
        return (MockHttpSession)mvc.perform(post("/login").with(csrf()).param("username",email).param("password",password)).andExpect(redirectedUrl("/")).andReturn().getRequest().getSession(false);
    }
    String code() throws Exception {
        String page=mvc.perform(post("/profile/recovery").with(user(email)).with(csrf()).param("currentPassword","OriginalPass42!"))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control",containsString("no-store"))).andReturn().getResponse().getContentAsString();
        Matcher m=Pattern.compile("id=\"recovery-code\"[^>]*>([^<]+)").matcher(page); assertThat(m.find()).isTrue(); return m.group(1).strip();
    }
    @Test void publicRecoveryPagesAndLinksAreAvailable() throws Exception {
        for(String path:new String[]{"/account/find-email","/account/forgot-password","/account/reset","/account/reset-with-code"})
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(header().string("Referrer-Policy","no-referrer"));
        mvc.perform(get("/login")).andExpect(content().string(containsString("/account/find-email"))).andExpect(content().string(containsString("/account/forgot-password")));
        mvc.perform(get("/profile/recovery")).andExpect(status().is3xxRedirection());
    }
    @Test void codeRequiresCurrentPasswordAndCsrfAndOnlyHashIsStored() throws Exception {
        mvc.perform(post("/profile/recovery").with(user(email)).with(csrf()).param("currentPassword","wrong")).andExpect(status().isBadRequest());
        mvc.perform(post("/profile/recovery").with(user(email)).param("currentPassword","OriginalPass42!")).andExpect(status().isForbidden());
        String code=code(); assertThat(code).hasSize(43);
        String hash=db.queryForObject("select recovery_code_hash from account_recovery where user_id=(select id from app_user where email=?)",String.class,email);
        assertThat(hash).hasSize(64).isNotEqualTo(code);
        mvc.perform(get("/profile/recovery").with(user(email))).andExpect(content().string(not(containsString(code))));
    }
    @Test void emailLookupNeedsValidCodeAndDoesNotConsumeIt() throws Exception {
        String code=code();
        mvc.perform(post("/account/find-email").with(csrf()).param("code",code)).andExpect(status().isOk()).andExpect(content().string(containsString(email)));
        mvc.perform(post("/account/find-email").with(csrf()).param("code",code)).andExpect(status().isOk());
        mvc.perform(post("/account/find-email").with(csrf()).param("code","x".repeat(43))).andExpect(status().isBadRequest()).andExpect(content().string(not(containsString(email))));
    }
    @Test void regenerationInvalidatesOldCode() throws Exception {
        String old=code(), current=code(); assertThat(current).isNotEqualTo(old);
        mvc.perform(post("/account/find-email").with(csrf()).param("code",old)).andExpect(status().isBadRequest());
        mvc.perform(post("/account/find-email").with(csrf()).param("code",current)).andExpect(status().isOk());
    }
    @Test void codeResetChangesLoginConsumesCodeAndInvalidatesExistingSession() throws Exception {
        MockHttpSession old=login("OriginalPass42!"); String code=code();
        mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password","NewPassword42!").param("confirmPassword","NewPassword42!"))
            .andExpect(redirectedUrl("/login?passwordReset"));
        mvc.perform(get("/profile").session(old)).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").with(csrf()).param("username",email).param("password","OriginalPass42!")).andExpect(redirectedUrl("/login?error"));
        login("NewPassword42!");
        mvc.perform(post("/account/find-email").with(csrf()).param("code",code)).andExpect(status().isBadRequest());
        mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password","AnotherPass42!").param("confirmPassword","AnotherPass42!"))
            .andExpect(status().isBadRequest());
    }
    @Test void invalidPasswordDoesNotConsumeCode() throws Exception {
        String code=code();
        for(String[] pair:new String[][]{{"short","short"},{"NewPassword42!","DifferentPass42!"},{"한".repeat(30),"한".repeat(30)}})
            mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password",pair[0]).param("confirmPassword",pair[1])).andExpect(status().isBadRequest());
        mvc.perform(post("/account/find-email").with(csrf()).param("code",code)).andExpect(status().isOk());
        login("OriginalPass42!");
    }
    @Test void absentSmtpIsExplicitAndNeverRevealsAnAccount() throws Exception {
        for(String address:new String[]{email,"missing@example.com"})
            mvc.perform(post("/account/forgot-password").with(csrf()).param("email",address)).andExpect(status().isServiceUnavailable()).andExpect(content().string(containsString("메일")));
        mvc.perform(post("/account/reset").with(csrf()).param("token","x".repeat(43)).param("password","NewPassword42!").param("confirmPassword","NewPassword42!"))
            .andExpect(status().isBadRequest());
    }
    @Test void concurrentUseOfSameCodeAllowsExactlyOneReset() throws Exception {
        String code=code(); var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        var start=new java.util.concurrent.CountDownLatch(1);
        try {
            java.util.concurrent.Callable<Integer> reset=() -> { start.await(); return mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password","RaceNewPassword42!").param("confirmPassword","RaceNewPassword42!")).andReturn().getResponse().getStatus(); };
            var first=pool.submit(reset); var second=pool.submit(reset); start.countDown();
            assertThat(java.util.List.of(first.get(5,java.util.concurrent.TimeUnit.SECONDS),second.get(5,java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder(302,400);
        } finally { pool.shutdownNow(); }
    }
    @Test void resetAlsoClosesAnAlreadyOpenChatStream() throws Exception {
        MockHttpSession session=login("OriginalPass42!"); String code=code();
        Long team=teams.create(email,new Forms.TeamForm("복구 세션 팀",java.time.LocalDate.of(2026,12,31),""));
        var stream=mvc.perform(get("/teams/"+team+"/events").session(session)).andExpect(request().asyncStarted()).andReturn();
        mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password","NewPassword42!").param("confirmPassword","NewPassword42!")).andExpect(status().is3xxRedirection());
        stream.getAsyncResult(4000);
        mvc.perform(get("/profile").session(session)).andExpect(status().is3xxRedirection());
    }

    @Test void passwordVerifiedBeforeResetCannotReceiveNewSessionVersion() throws Exception {
        String code=code(); var verified=new java.util.concurrent.CountDownLatch(1); var resume=new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.doAnswer(invocation -> {
            boolean valid=(boolean)invocation.callRealMethod();
            if(valid) { verified.countDown(); if(!resume.await(4,java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("login release timeout"); }
            return valid;
        }).when(encoder).matches(org.mockito.ArgumentMatchers.eq("OriginalPass42!"),org.mockito.ArgumentMatchers.anyString());
        var pool=java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var login=pool.submit(() -> mvc.perform(post("/login").with(csrf()).param("username",email).param("password","OriginalPass42!")).andReturn());
            assertThat(verified.await(3,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            mvc.perform(post("/account/reset-with-code").with(csrf()).param("code",code).param("password","RacePassword42!").param("confirmPassword","RacePassword42!")).andExpect(status().is3xxRedirection());
            resume.countDown(); var result=login.get(5,java.util.concurrent.TimeUnit.SECONDS);
            MockHttpSession stale=(MockHttpSession)result.getRequest().getSession(false);
            mvc.perform(get("/profile").session(stale)).andExpect(status().is3xxRedirection());
        } finally { resume.countDown(); pool.shutdownNow(); }
    }

}
