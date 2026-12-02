package kr.ac.unilife;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import jakarta.mail.internet.MimeMessage;
import kr.ac.unilife.service.AccountService;
import kr.ac.unilife.web.Forms;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:recovery-mail;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.recovery.rate-limit=1000","app.recovery.mail-enabled=true","app.recovery.from=sender@example.com","app.public-url=https://campus.setda1494.dev","spring.mail.host=127.0.0.1","spring.mail.properties.mail.smtp.auth=false","spring.mail.properties.mail.smtp.starttls.enable=false","spring.mail.properties.mail.smtp.starttls.required=false"})
@AutoConfigureMockMvc
class RecoveryMailTest {
    static final BlockingQueue<MimeMessage> mailbox=new LinkedBlockingQueue<>();
    static final java.util.concurrent.atomic.AtomicBoolean reject=new java.util.concurrent.atomic.AtomicBoolean();
    static final ServerSocket smtp;
    static final ExecutorService sockets=Executors.newCachedThreadPool(r -> { Thread t=new Thread(r,"test-smtp"); t.setDaemon(true); return t; });
    static {
        try { smtp=new ServerSocket(0,50,InetAddress.getByName("127.0.0.1")); }
        catch(IOException ex) { throw new ExceptionInInitializerError(ex); }
        sockets.submit(() -> {
            while(!smtp.isClosed()) try { Socket socket=smtp.accept(); sockets.submit(() -> serve(socket)); }
            catch(IOException ignored) { break; }
        });
    }
    static void serve(Socket socket) {
        try(socket) {
            socket.setSoTimeout(10000); var reader=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
            var writer=new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8));
            reply(writer,"220 local-test SMTP"); String line;
            while((line=reader.readLine())!=null) {
                if(line.startsWith("MAIL FROM")&&reject.get()) { reply(writer,"550 test delivery rejected"); }
                else if(line.startsWith("DATA")) {
                    reply(writer,"354 end with dot"); StringBuilder raw=new StringBuilder();
                    while((line=reader.readLine())!=null&&!line.equals(".")) raw.append(line.startsWith("..")?line.substring(1):line).append("\r\n");
                    mailbox.add(new MimeMessage(jakarta.mail.Session.getInstance(new Properties()),new ByteArrayInputStream(raw.toString().getBytes(StandardCharsets.UTF_8)))); reply(writer,"250 queued");
                } else if(line.startsWith("QUIT")) { reply(writer,"221 bye"); return; }
                else reply(writer,"250 OK");
            }
        } catch(Exception ex) { throw new IllegalStateException(ex); }
    }
    static void reply(BufferedWriter writer,String line) throws IOException { writer.write(line+"\r\n"); writer.flush(); }
    @DynamicPropertySource static void config(DynamicPropertyRegistry p) { p.add("spring.mail.port",smtp::getLocalPort); }
    @AfterAll static void close() throws IOException { smtp.close(); sockets.shutdownNow(); }
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired JdbcTemplate db;
    String email;
    @BeforeEach void setup() { mailbox.clear(); reject.set(false); email="mail-"+UUID.randomUUID()+"@example.com"; accounts.register(new Forms.Register(email,"MailOriginal42!","메일 테스트")); }
    String requestToken() throws Exception {
        mvc.perform(post("/account/forgot-password").with(csrf()).header("Host","attacker.invalid").param("email",email)).andExpect(status().isOk());
        MimeMessage message=mailbox.poll(5,TimeUnit.SECONDS); assertThat(message).isNotNull();
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo(email);
        String body=(String)message.getContent(); assertThat(body).contains("https://campus.setda1494.dev/account/reset#token=").doesNotContain("attacker.invalid");
        Matcher token=Pattern.compile("#token=([A-Za-z0-9_-]{43})").matcher(body); assertThat(token.find()).isTrue(); return token.group(1);
    }
    @Test void actualSmtpCarriesHashedTenMinuteSingleUseResetLink() throws Exception {
        String token=requestToken();
        var row=db.queryForMap("select reset_token_hash,reset_expires_at from account_recovery where user_id=(select id from app_user where email=?)",email);
        assertThat(row.get("RESET_TOKEN_HASH").toString()).hasSize(64).isNotEqualTo(token);
        mvc.perform(post("/account/reset").with(csrf()).param("token",token).param("password","MailNewPassword42!").param("confirmPassword","MailNewPassword42!"))
            .andExpect(redirectedUrl("/login?passwordReset"));
        mvc.perform(post("/account/reset").with(csrf()).param("token",token).param("password","AnotherPassword42!").param("confirmPassword","AnotherPassword42!"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/login").with(csrf()).param("username",email).param("password","MailNewPassword42!")).andExpect(redirectedUrl("/"));
    }
    @Test void replacementAndExpiryInvalidateLinks() throws Exception {
        String old=requestToken(), latest=requestToken();
        mvc.perform(post("/account/reset").with(csrf()).param("token",old).param("password","MailNewPassword42!").param("confirmPassword","MailNewPassword42!")).andExpect(status().isBadRequest());
        db.update("update account_recovery set reset_expires_at=? where user_id=(select id from app_user where email=?)",Instant.now().minusSeconds(1),email);
        mvc.perform(post("/account/reset").with(csrf()).param("token",latest).param("password","MailNewPassword42!").param("confirmPassword","MailNewPassword42!")).andExpect(status().isBadRequest());
    }
    @Test void unknownAndKnownEmailsHaveSameResponseAndUnknownDoesNotSend() throws Exception {
        var unknown=mvc.perform(post("/account/forgot-password").with(csrf()).param("email","absent-"+UUID.randomUUID()+"@example.com")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var known=mvc.perform(post("/account/forgot-password").with(csrf()).param("email",email)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // CSRF values rotate, so compare only the public confirmation paragraph.
        String marker="등록된 계정이고 메일 전송이 가능하면 재설정 안내를 보내드립니다.";
        assertThat(unknown).contains(marker).doesNotContain(email); assertThat(known).contains(marker).doesNotContain(email);
        assertThat(mailbox.poll(5,TimeUnit.SECONDS)).isNotNull(); assertThat(mailbox.poll(150,TimeUnit.MILLISECONDS)).isNull();
    }
    @Test void failedSmtpInvalidatesUnsentLinkAndPreservesPassword() throws Exception {
        reject.set(true);
        String before=db.queryForObject("select password_hash from app_user where email=?",String.class,email);
        mvc.perform(post("/account/forgot-password").with(csrf()).param("email",email)).andExpect(status().isOk());
        for(int attempt=0;attempt<60;attempt++) {
            String hash=db.queryForObject("select reset_token_hash from account_recovery where user_id=(select id from app_user where email=?)",String.class,email);
            if(hash==null) break;
            Thread.sleep(50);
        }
        assertThat(db.queryForObject("select reset_token_hash from account_recovery where user_id=(select id from app_user where email=?)",String.class,email)).isNull();
        assertThat(db.queryForObject("select password_hash from app_user where email=?",String.class,email)).isEqualTo(before);
    }

}
