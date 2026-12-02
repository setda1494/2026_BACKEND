package kr.ac.unilife;

import java.net.*;
import java.net.http.*;
import java.util.regex.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"spring.profiles.active=public","spring.datasource.url=jdbc:h2:mem:public-profile;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.recovery.mail-enabled=false","app.recovery.rate-limit=1"})
class PublicProfileTest {
    @LocalServerPort int port;
    @Test void localTunnelHeadersSetSecureCookieAndSeparatePublicClientLimits() throws Exception {
        HttpClient client=HttpClient.newHttpClient(); URI root=URI.create("http://127.0.0.1:"+port);
        var login=client.send(HttpRequest.newBuilder(root.resolve("/login")).header("CF-Connecting-IP","203.0.113.50").header("X-Forwarded-Proto","https").GET().build(),HttpResponse.BodyHandlers.ofString());
        assertThat(login.statusCode()).isEqualTo(200);
        String setCookie=login.headers().firstValue("set-cookie").orElseThrow(); assertThat(setCookie).contains("Secure");
        String cookie=setCookie.split(";",2)[0]; Matcher token=Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(login.body()); assertThat(token.find()).isTrue();
        String body="email=missing%40example.com&_csrf="+URLEncoder.encode(token.group(1),java.nio.charset.StandardCharsets.UTF_8);
        for(String[] expectation:new String[][]{{"203.0.113.50","503"},{"203.0.113.50","429"},{"203.0.113.51","503"}}) {
            var response=client.send(HttpRequest.newBuilder(root.resolve("/account/forgot-password")).header("CF-Connecting-IP",expectation[0]).header("X-Forwarded-Proto","https").header("Cookie",cookie).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(Integer.parseInt(expectation[1]));
        }
    }
}
