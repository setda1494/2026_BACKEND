package kr.ac.unilife.service;

import kr.ac.unilife.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:university-refresh;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.university.refresh-on-startup=false"})
@Transactional
@AutoConfigureMockMvc
class UniversityCatalogRefreshTest {
    @Autowired UniversityCatalogService catalog;
    @Autowired UniversityRepository universities;
    @Autowired MockMvc mvc;

    @Test void publicSearchIncludesValidatedFilterAndType() throws Exception {
        mvc.perform(get("/api/universities").param("q","동양미래").param("region","서울특별시").param("schoolType","COLLEGE"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].schoolType").value("COLLEGE"));
        mvc.perform(get("/api/universities").param("schoolType","invalid")).andExpect(status().isBadRequest());
    }

    @Test void filtersOfficialTypeAndRegionWithoutChangingExistingSearch() {
        assertThat(catalog.search("동양미래", "서울특별시", "COLLEGE")).hasSize(1)
            .allMatch(u -> "COLLEGE".equals(u.getSchoolType()));
        assertThat(catalog.search("동양미래", "서울특별시", "UNIV")).isEmpty();
        assertThat(catalog.search("연세", "서울특별시", "UNIV")).extracting(University::getCampusName).containsExactly("신촌캠퍼스");
        assertThat(catalog.search("연세")).hasSizeGreaterThan(1);
        assertThatThrownBy(() -> catalog.search("", "가짜지역", "UNIV")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> catalog.search("", "", "학교")).isInstanceOf(ResponseStatusException.class);
    }

    @Test void bootstrapPreservesExistingIdsDetailsAndCalendarStatus() throws Exception {
        University existing=universities.findByCatalogKey("dongyang-mirae-main").orElseThrow();
        Long id=existing.getId();
        existing.updateCatalogDetails(null,"갱신된 이름",existing.getCampusName(),existing.getRegion(),existing.getOfficialWebsite(),null);
        existing.setCalendarSupportStatus("DEGRADED");
        catalog.run(null);
        assertThat(universities.findById(id)).hasValueSatisfying(u -> {
            assertThat(u.getName()).isEqualTo("갱신된 이름");
            assertThat(u.getCalendarSupportStatus()).isEqualTo("DEGRADED");
            assertThat(u.getSchoolType()).isEqualTo("COLLEGE");
        });
        assertThat(universities.count()).isEqualTo(442);
    }

    @Test void completeOfficialRefreshPreservesIdsAndProviderState() throws Exception {
        University existing=universities.findByCatalogKey("dongyang-mirae-main").orElseThrow();
        Long id=existing.getId();
        existing.setCalendarSupportStatus("DEGRADED");
        String providerUrl=existing.getCalendarSourceUrl();
        byte[] fixture=getClass().getResourceAsStream("/catalog/official-fields.json").readAllBytes();
        assertThat(catalog.importOfficialJson(fixture)).isEqualTo(442);
        assertThat(universities.count()).isEqualTo(442);
        assertThat(universities.findById(id)).hasValueSatisfying(u -> {
            assertThat(u.getSchoolType()).isEqualTo("COLLEGE");
            assertThat(u.getCalendarSupportStatus()).isEqualTo("DEGRADED");
            assertThat(u.getCalendarSourceUrl()).isEqualTo(providerUrl);
        });
        var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
        var rows=(com.fasterxml.jackson.databind.node.ArrayNode)mapper.readTree(fixture);
        var incomplete=rows.deepCopy(); incomplete.remove(incomplete.size()-1);
        assertThatThrownBy(() -> catalog.importOfficialJson(mapper.writeValueAsBytes(incomplete))).isInstanceOf(java.io.IOException.class);
        var selected=rows.findParents("UNIV_SE_NM").stream().filter(r -> "대학".equals(r.path("UNIV_SE_NM").asText())).findFirst().orElseThrow();
        rows.add(selected.deepCopy());
        assertThatThrownBy(() -> catalog.importOfficialJson(mapper.writeValueAsBytes(rows))).isInstanceOf(java.io.IOException.class).hasMessageContaining("Duplicate");
        assertThat(universities.count()).isEqualTo(442);
    }

    @Test void incompleteMalformedAndDuplicateRefreshNeverMutatesCache() {
        Long id=universities.findByCatalogKey("dongyang-mirae-main").orElseThrow().getId();
        for(String json : new String[]{"[]", "{}", "[{\"UNIV_SE_NM\":\"대학\"}]", "not json"}) {
            assertThatThrownBy(() -> catalog.importOfficialJson(json.getBytes(StandardCharsets.UTF_8))).isInstanceOf(java.io.IOException.class);
            assertThat(universities.count()).isEqualTo(442);
            assertThat(universities.findById(id)).isPresent();
        }
    }
}
