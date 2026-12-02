package kr.ac.unilife;

import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:recommendations;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.ai.cooldown-seconds=0"})
@AutoConfigureMockMvc
class RecommendationBoundaryTest {
    static final AtomicReference<String> payload=new AtomicReference<>("");
    static final AtomicReference<String> mode=new AtomicReference<>("ok");
    static final HttpServer server;
    static {
        try {
            server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/api/generate",exchange -> {
                String input=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8); payload.set(input);
                ObjectMapper mapper=new ObjectMapper(); JsonNode request=mapper.readTree(input);
                String prompt=request.path("prompt").asText(); long id=Long.parseLong(prompt.split("ITEM_ID=")[1].split(";")[0]);
                String result=switch(mode.get()) {
                    case "invalid" -> "not-json";
                    case "unknown" -> mapper.writeValueAsString(Map.of("summary","잘못된 항목","suggestions",List.of(Map.of("itemId",Long.MAX_VALUE,"action","실행","reason","테스트","minutes",25))));
                    default -> mapper.writeValueAsString(Map.of("summary","<script>모델 출력</script>","suggestions",List.of(Map.of("itemId",id,"action","첫 문단 작성","reason","마감이 가까워요","minutes",25))));
                };
                byte[] response=mapper.writeValueAsBytes(Map.of("response",result));
                exchange.getResponseHeaders().set("Content-Type","application/json");
                exchange.sendResponseHeaders(mode.get().equals("unavailable")?503:200,response.length); exchange.getResponseBody().write(response); exchange.close();
            }); server.start();
        } catch(Exception ex) { throw new ExceptionInInitializerError(ex); }
    }
    @DynamicPropertySource static void config(DynamicPropertyRegistry r) { r.add("app.ai.url",() -> "http://127.0.0.1:"+server.getAddress().getPort()); }
    @AfterAll static void stop() { server.stop(0); }
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired PlannerService planner;
    String email;
    @BeforeEach void setup() {
        mode.set("ok"); payload.set(""); email="local-ai-"+UUID.randomUUID()+"@example.com";
        accounts.register(new Forms.Register(email,"TestOnlyLocal42!","개인 이름 비공개"));
        planner.saveItem(email,null,new Forms.ItemForm(Kind.ASSIGNMENT,"에세이 초안",LocalDateTime.now().plusDays(1),Priority.HIGH,Progress.PLANNED,null,"전송하면 안 되는 메모"));
    }
    @Test void modelReceivesOnlyOwnedMinimalDataAndOutputIsEscaped() throws Exception {
        mvc.perform(post("/recommendations").with(user(email)).with(csrf())).andExpect(status().isOk())
            .andExpect(content().string(containsString("첫 문단 작성"))).andExpect(content().string(containsString("&lt;script&gt;")));
        assertThat(payload.get()).contains("에세이 초안").doesNotContain(email,"개인 이름 비공개","전송하면 안 되는 메모","OPENAI_API_KEY");
        JsonNode input=new ObjectMapper().readTree(payload.get());
        assertThat(input.path("model").asText()).isEqualTo("qwen3:8b"); assertThat(input.path("stream").asBoolean()).isFalse();
    }
    @Test void unknownModelItemIdsCannotBecomeLinks() throws Exception {
        mode.set("unknown");
        mvc.perform(post("/recommendations").with(user(email)).with(csrf())).andExpect(status().isBadGateway());
    }
    @Test void malformedModelOutputIsAnExplicitError() throws Exception {
        mode.set("invalid");
        mvc.perform(post("/recommendations").with(user(email)).with(csrf())).andExpect(status().isBadGateway());
    }
    @Test void localModelFailureDoesNotFallbackToAnotherProvider() throws Exception {
        mode.set("unavailable");
        mvc.perform(post("/recommendations").with(user(email)).with(csrf())).andExpect(status().isServiceUnavailable());
    }
    @Test void outgoingSchemaConstrainsReferencesAndStudyDuration() throws Exception {
        mvc.perform(post("/recommendations").with(user(email)).with(csrf())).andExpect(status().isOk());
        JsonNode schema=new ObjectMapper().readTree(payload.get()).path("format").path("properties").path("suggestions");
        assertThat(schema.path("maxItems").asInt()).isEqualTo(1);
        assertThat(schema.path("items").path("properties").path("itemId").path("enum").isArray()).isTrue();
        assertThat(schema.path("items").path("properties").path("minutes").path("minimum").asInt()).isEqualTo(5);
        assertThat(schema.path("items").path("properties").path("minutes").path("maximum").asInt()).isEqualTo(180);
    }

}
