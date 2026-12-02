package kr.ac.unilife;

import java.time.*;
import java.util.*;
import java.util.regex.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.HtmlUtils;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:ui-presentation;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class UiPresentationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired PlannerService planner;
    String email;
    @BeforeEach void setup() { email="ui-"+UUID.randomUUID()+"@example.com"; accounts.register(new Forms.Register(email,"UiTestOnlyPass42!","UI 확인")); }
    @Test void themeBackgroundsLoadBeforeLoginWhilePrivatePagesStayProtected() throws Exception {
        for(String theme:new String[]{"light","dark"}) {
            byte[] image=mvc.perform(get("/images/backgrounds/campus-glass-"+theme+".webp"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/webp"))
                .andReturn().getResponse().getContentAsByteArray();
            assertThat(new String(image,0,4,java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("RIFF");
            assertThat(new String(image,8,4,java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("WEBP");
        }
        for(String path:new String[]{"/","/courses","/profile","/images/private.webp"})
            mvc.perform(get(path)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }
    @Test void completionUsesExistingEndpointWithoutLosingTitleNotesPriorityOrCourse() throws Exception {
        planner.saveCourse(email,null,new Forms.CourseForm("연결 수업",1,LocalTime.of(9,0),LocalTime.of(10,0),"101"));
        Long course=((Number)planner.courses(email).getFirst().get("id")).longValue();
        planner.saveItem(email,null,new Forms.ItemForm(Kind.TODO,"제목 & <보존>",LocalDateTime.of(2026,12,10,18,0),Priority.HIGH,Progress.IN_PROGRESS,course,"메모 첫 줄\n둘째 줄 & <보존>"));
        Long id=((Number)planner.items(email,Kind.TODO).getFirst().get("id")).longValue();
        for(String expected:new String[]{"DONE","PLANNED"}) {
            String page=mvc.perform(get("/items?kind=TODO").with(user(email))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            Matcher form=Pattern.compile("<form[^>]*data-completion-form[^>]*>(.*?)</form>",Pattern.DOTALL).matcher(page); assertThat(form.find()).isTrue();
            var request=post("/items/"+id).with(user(email)).with(csrf());
            Matcher fields=Pattern.compile("<input[^>]*name=\"([^\"]+)\"[^>]*value=\"([^\"]*)\"").matcher(form.group(1));
            while(fields.find()) if(!fields.group(1).equals("_csrf")) request.param(fields.group(1),HtmlUtils.htmlUnescape(fields.group(2)));
            Matcher notes=Pattern.compile("<textarea name=\"notes\"[^>]*>(.*?)</textarea>",Pattern.DOTALL).matcher(form.group(1)); assertThat(notes.find()).isTrue();
            request.param("notes",HtmlUtils.htmlUnescape(notes.group(1)));
            mvc.perform(request).andExpect(status().is3xxRedirection());
            var item=planner.item(email,id);
            assertThat(item).containsEntry("status",expected).containsEntry("title","제목 & <보존>").containsEntry("notes","메모 첫 줄\n둘째 줄 & <보존>").containsEntry("priority","HIGH").containsEntry("courseId",course).containsEntry("dueAt","2026-12-10T18:00");
        }
    }
    @Test void mainWeekIsMondayToFridayAndExistingWeekendClassesRemainAvailable() throws Exception {
        planner.saveCourse(email,null,new Forms.CourseForm("토요일 실습",6,LocalTime.of(10,0),LocalTime.of(12,0),"실습실"));
        mvc.perform(get("/courses").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("월요일부터 금요일 시간표"))).andExpect(content().string(containsString("주말 수업 확인"))).andExpect(content().string(containsString("토요일 실습")));
    }
    @Test void authRecoveryAndSettingsScreensHaveThemeControlsAndExistingRoutes() throws Exception {
        for(String path:new String[]{"/login","/register","/account/find-email","/account/forgot-password","/account/reset","/account/reset-with-code"})
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().string(containsString("data-theme-toggle")));
        mvc.perform(get("/profile").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("data-set-theme=\"dark\""))).andExpect(content().string(containsString("/profile/recovery")));
    }
}
