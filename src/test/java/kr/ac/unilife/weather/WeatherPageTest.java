package kr.ac.unilife.weather;
import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:weather-page;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class WeatherPageTest {
 @Autowired AccountService accounts;@Autowired UniversityRepository schools;@Autowired MockMvc mvc;@Autowired ObjectMapper json;@MockitoBean WeatherClient client;
 @Test void selectedSchoolWorksAcrossRealClosedTransactionAndReusesRegionCache()throws Exception{
  var school=schools.findByCatalogKey("dongyang-mirae-main").orElseThrow();String email="weather-"+UUID.randomUUID()+"@example.com";accounts.register(new Forms.Register(email,"SafeWeatherPage42!","날씨 검증",school.getId()));
  String today=LocalDate.now(ZoneId.of("Asia/Seoul")).toString();when(client.fetch(any())).thenReturn(json.readTree("{\"timezone\":\"Asia/Seoul\",\"daily\":{\"time\":[\""+today+"\"],\"temperature_2m_max\":[15],\"temperature_2m_min\":[7],\"weather_code\":[0]}}"));
  mvc.perform(get("/weather").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("서울")));
  mvc.perform(get("/").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("동양미래대학교")));
  mvc.perform(get("/profile").with(user(email))).andExpect(status().isOk()).andExpect(content().string(containsString("동양미래대학교")));
  verify(client,times(1)).fetch(any());
 }
}
