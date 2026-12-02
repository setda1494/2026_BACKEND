package kr.ac.unilife;

import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.ac.unilife.domain.UserRepository;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:jwt-api;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.calendar.sync-enabled=false","app.calendar.sync-on-startup=false"})
@AutoConfigureMockMvc @Transactional
class JwtApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountService accounts;
    @Autowired UserRepository users;
    String email;
    static final String PASSWORD="TestOnlyPass42!";
    @BeforeEach void register() { email=UUID.randomUUID()+"@example.com";accounts.register(new Forms.Register(email,PASSWORD,"학생")); }
    String token() throws Exception {
        var result=mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(mapper.writeValueAsString(Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("tokenType").value("Bearer")).andExpect(jsonPath("expiresIn").value(900)).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();assertThat(result.getResponse().getCookies()).isEmpty();
        return mapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
    @Test void loginAndBearerAuthenticateWithoutSessionAndCannotUseTokenAsCookie() throws Exception {
        String jwt=token();
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+jwt)).andExpect(status().isOk()).andExpect(jsonPath("email").value(email));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").cookie(new jakarta.servlet.http.Cookie("accessToken",jwt))).andExpect(status().isUnauthorized());
    }
    @Test void bearerCanReadCalendarButDoesNotGrantBrowserFormAccess() throws Exception {
        String jwt=token();
        mvc.perform(get("/api/calendar/events").header("Authorization","Bearer "+jwt).param("start","2026-12-01").param("end","2026-12-02")).andExpect(status().isOk());
        mvc.perform(get("/profile").header("Authorization","Bearer "+jwt)).andExpect(status().is3xxRedirection());
    }
    @Test void wrongPasswordAndMalformedInputAreRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email,"password","wrong"))))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("error").value("invalid_credentials"));
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{}" )).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email,"password","가".repeat(70))))).andExpect(status().isUnauthorized());
    }
    @Test void logoutRejectsOnlyThatTokenAndDoesNotCreateSession() throws Exception {
        String first=token(),second=token();
        var result=mvc.perform(post("/api/auth/logout").header("Authorization","Bearer "+first)).andExpect(status().isNoContent()).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+first)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+second)).andExpect(status().isOk());
    }
    @Test void changedCredentialVersionInvalidatesToken() throws Exception {
        String jwt=token();var user=accounts.current(email);user.setCredentialVersion(user.getCredentialVersion()+1);users.saveAndFlush(user);
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+jwt)).andExpect(status().isUnauthorized());
    }
    @Test void forgedTokenAndCookieSessionFallbackAreRejected() throws Exception {
        String jwt=token();String[] parts=jwt.split("\\.");String forged=parts[0]+"."+parts[1]+"."+(parts[2].charAt(0)=='A'?"B":"A")+parts[2].substring(1);
        var form=mvc.perform(post("/login").with(csrf()).param("username",email).param("password",PASSWORD)).andExpect(redirectedUrl("/")).andReturn();
        var session=(MockHttpSession)form.getRequest().getSession(false);
        mvc.perform(get("/api/auth/me").session(session).header("Authorization","Bearer "+forged)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        mvc.perform(get("/profile").session(session)).andExpect(status().isOk());
    }
    @Test void existingSessionLoginLogoutAndCsrfRemain() throws Exception {
        mvc.perform(post("/login").param("username",email).param("password",PASSWORD)).andExpect(status().isForbidden());
        var form=mvc.perform(post("/login").with(csrf()).param("username",email).param("password",PASSWORD)).andExpect(redirectedUrl("/")).andReturn();
        var session=(MockHttpSession)form.getRequest().getSession(false);
        mvc.perform(get("/").session(session)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
    }
}
