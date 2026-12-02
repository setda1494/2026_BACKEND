package kr.ac.unilife;

import kr.ac.unilife.service.AccountService;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:source-viewer;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc @Transactional
class SourceViewerTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    String account() { String email=UUID.randomUUID()+"@example.com";accounts.register(new Forms.Register(email,"TestOnlyPass42!","소스 검증"));return email; }
    @Test void anonymousSourceRequiresLogin() throws Exception {
        mvc.perform(get("/source")).andExpect(status().is3xxRedirection());
    }
    @Test void sourceHtmlIsEscapedAndOnlyListedFilesAreReadable() throws Exception {
        String email=account();
        mvc.perform(get("/source").with(user(email)).param("file","src/main/resources/templates/calendar.mustache"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("&lt;script")))
            .andExpect(content().string(not(containsString("<script src=\"/js/vendor/fullcalendar"))));
        for(String path:new String[]{".runtime/kasi-key",".runtime/mail.json","../../etc/passwd",".env"})
            mvc.perform(get("/source").with(user(email)).param("file",path)).andExpect(status().isNotFound());
    }
    @Test void navigationAndSearchAreConnectedWithoutRunningSource() throws Exception {
        String email=account();
        mvc.perform(get("/source").with(user(email)).param("q","CalendarController"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("사이트 코드"))).andExpect(content().string(containsString("CalendarController.java")));
        mvc.perform(get("/source").with(user(email)).param("q","x".repeat(101))).andExpect(status().isBadRequest());
    }
}
