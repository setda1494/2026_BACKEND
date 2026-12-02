package kr.ac.unilife;

import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:university-catalog;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class UniversityCatalogTest {
    @Autowired UniversityCatalogService catalog;
    @Autowired UniversityRepository universities;
    @Autowired AccountService accounts;
    @Autowired ItemRepository items;
    @Autowired TeamRepository teams;
    @Autowired MockMvc mvc;

    @Test void officialNationalSnapshotContains442DistinctSchoolsAndStableKeys() throws Exception {
        assertThat(universities.count()).isEqualTo(442);
        assertThat(universities.findByCatalogKey("dongyang-mirae-main")).isPresent();
        assertThat(universities.findByCatalogKey("seoul-national-main")).isPresent();
        assertThat(universities.findByCatalogKey("yonsei-sinchon")).isPresent();
        assertThat(universities.findByCatalogKey("korea-seoul")).isPresent();
        assertThat(catalog.search("연세대학교")).extracting(University::getCampusName).contains("신촌캠퍼스","미래 · 분교");
        University selected=universities.findByCatalogKey("dongyang-mirae-main").orElseThrow();
        selected.setCalendarSupportStatus("DEGRADED");
        catalog.run(null);
        assertThat(universities.count()).isEqualTo(442);
        assertThat(selected.getCalendarSupportStatus()).isEqualTo("DEGRADED");
    }

    @Test void publicSearchIsBoundedAndSeparatesCampus() throws Exception {
        mvc.perform(get("/api/universities").param("q","연세"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("연세대학교"))
            .andExpect(jsonPath("$[0].campusName").isNotEmpty());
        assertThat(catalog.search("연세")).allMatch(u -> u.getName().contains("연세"));
        assertThat(catalog.search("")).hasSizeLessThanOrEqualTo(30);
        University campus = new University("test-yonsei-campus",null,"연세대학교","검증용 별도캠퍼스","테스트","https://www.yonsei.ac.kr",null);
        universities.saveAndFlush(campus);
        assertThat(catalog.search("검증용 별도캠퍼스")).extracting(University::getCatalogKey).containsExactly("test-yonsei-campus");
        assertThat(catalog.search("연세")).extracting(University::getId).doesNotHaveDuplicates();
        assertThat(catalog.search("%_" )).isEmpty();
        for(int i=0;i<35;i++) universities.save(new University("bounded-test-"+i,null,"검색제한대학교"+i,"본교","테스트","https://www.snu.ac.kr",null));
        universities.flush();
        assertThat(catalog.search("검색제한대학교")).hasSize(30);
        mvc.perform(post("/api/universities").with(csrf())).andExpect(status().is3xxRedirection());
    }

    @Test void registrationSupportsOldConstructorAndRejectsUnknownUniversity() throws Exception {
        String email=UUID.randomUUID()+"@example.com";
        accounts.register(new Forms.Register(email,"TestOnlyPass42!","학생"));
        assertThat(accounts.current(email).getUniversity()).isNull();
        assertThatThrownBy(() -> accounts.register(new Forms.Register(UUID.randomUUID()+"@example.com","TestOnlyPass42!","학생",Long.MAX_VALUE)))
            .isInstanceOf(ResponseStatusException.class);
        assertThat(new Forms.Profile(" 이름 ").name()).isEqualTo("이름");
        mvc.perform(post("/register").with(csrf()).param("email",UUID.randomUUID()+"@example.com").param("password","TestOnlyPass42!").param("name","학생").param("universityId",String.valueOf(Long.MAX_VALUE)))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/register")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"universityId\"")));
    }

    @Test void changingSchoolPreservesPersonalItemsAndTeams() {
        University first=universities.findByCatalogKey("dongyang-mirae-main").orElseThrow();
        University second=universities.findByCatalogKey("seoul-national-main").orElseThrow();
        String email=UUID.randomUUID()+"@example.com";
        accounts.register(new Forms.Register(email,"TestOnlyPass42!","학생",first.getId()));
        AppUser user=accounts.current(email);
        WorkItem item=new WorkItem(); item.setOwner(user); item.setKind(Kind.ASSIGNMENT); item.setTitle("보존 과제"); item.setDueAt(LocalDateTime.now()); item.setPriority(Priority.NORMAL); item.setStatus(Progress.PLANNED); item.setNotes(""); items.saveAndFlush(item);
        Team team=new Team(); team.setOwner(user); team.setInviteCode(UUID.randomUUID().toString().replace("-","")); team.setName("보존 팀"); team.setDeadline(LocalDate.now().plusDays(1)); team.setDescription(""); teams.saveAndFlush(team);
        accounts.updateProfile(email,new Forms.Profile("새 이름",second.getId()));
        assertThat(accounts.current(email).getUniversity().getId()).isEqualTo(second.getId());
        assertThat(items.findById(item.getId())).isPresent(); assertThat(teams.findById(team.getId())).isPresent();
        assertThatThrownBy(() -> accounts.updateProfile(email,new Forms.Profile("잘못된 변경",Long.MAX_VALUE))).isInstanceOf(ResponseStatusException.class);
        assertThat(user.getName()).isEqualTo("새 이름");
        accounts.updateProfile(email,new Forms.Profile("학교 없음",null));
        assertThat(user.getUniversity()).isNull();
    }
}
