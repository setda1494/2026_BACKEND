package kr.ac.unilife.service;

import java.net.URI;
import java.util.Set;
import java.util.concurrent.*;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class RecoveryMailer {
    private final ObjectProvider<JavaMailSender> senders;
    private final boolean enabled;
    private final String from;
    private final String baseUrl;
    private final ThreadPoolExecutor queue=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(20),r -> { Thread t=new Thread(r,"unilife-recovery-mail"); t.setDaemon(true); return t; },new ThreadPoolExecutor.AbortPolicy());
    public RecoveryMailer(ObjectProvider<JavaMailSender> senders,@Value("${app.recovery.mail-enabled:false}") boolean enabled,@Value("${app.recovery.from:}") String from,@Value("${app.public-url:http://localhost:8080}") String baseUrl) {
        URI uri=URI.create(baseUrl);
        if(uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null||!(uri.getPath().isEmpty()||uri.getPath().equals("/"))||!("https".equals(uri.getScheme())||("http".equals(uri.getScheme())&&Set.of("localhost","127.0.0.1","[::1]","::1").contains(uri.getHost())))) throw new IllegalArgumentException("외부 공개 주소는 HTTPS URL이어야 합니다.");
        this.senders=senders; this.enabled=enabled; this.from=from; this.baseUrl=baseUrl.replaceAll("/$","");
        if(enabled&&(from.isBlank()||from.indexOf('\r')>=0||from.indexOf('\n')>=0||senders.getIfAvailable()==null)) throw new IllegalArgumentException("메일 발송 주소와 SMTP 설정이 필요합니다.");
    }
    public boolean available() { return enabled; }
    public void enqueue(Runnable work) {
        if(!available()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"이메일 발송이 아직 설정되지 않았습니다. 복구 코드를 사용하거나 운영자에게 메일 설정을 요청하세요.");
        try { queue.execute(work); } catch(RejectedExecutionException ex) { throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"메일 요청이 많습니다. 잠시 후 다시 시도해 주세요."); }
    }
    public void send(String recipient,String token) {
        SimpleMailMessage message=new SimpleMailMessage(); message.setFrom(from); message.setTo(recipient); message.setSubject("[대학생활] 비밀번호 재설정");
        message.setText("비밀번호 재설정을 요청하셨습니다. 아래 링크는 10분 동안 한 번만 사용할 수 있습니다.\n\n"+baseUrl+"/account/reset#token="+token+"\n\n브라우저에서 링크를 열어 새 비밀번호를 입력하세요.\n링크가 자동으로 입력되지 않으면 재설정 코드: "+token+"\n\n본인이 요청하지 않았다면 이 메일을 무시하세요. 기존 비밀번호는 변경되지 않습니다.");
        senders.getObject().send(message);
    }
    @PreDestroy void close() { queue.shutdownNow(); }
}
