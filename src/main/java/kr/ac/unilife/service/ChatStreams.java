package kr.ac.unilife.service;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class ChatStreams {
    private final ChatService chat;
    private final Map<SseEmitter,Connection> connections=new ConcurrentHashMap<>();
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r -> { Thread t=new Thread(r,"unilife-chat-events"); t.setDaemon(true); return t; });
    private static final class Connection {
        final String email; final Long team; final HttpSession session; volatile long cursor;
        Connection(String email,Long team,HttpSession session,long cursor) { this.email=email; this.team=team; this.session=session; this.cursor=cursor; }
    }
    public ChatStreams(ChatService chat) { this.chat=chat; timer.scheduleWithFixedDelay(this::poll,1,1,TimeUnit.SECONDS); }
    public SseEmitter open(String email,Long team,HttpSession session,long cursor) throws IOException {
        chat.list(email,team,cursor,null);
        if(session==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"다시 로그인해 주세요.");
        if(connections.size()>=100) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"채팅 연결이 많습니다. 잠시 후 다시 시도해 주세요.");
        if(!chat.validSession(email,session)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"다시 로그인해 주세요.");
        SseEmitter emitter=new SseEmitter(25000L);
        emitter.onCompletion(() -> connections.remove(emitter));
        emitter.onTimeout(() -> { connections.remove(emitter); emitter.complete(); });
        emitter.onError(error -> connections.remove(emitter));
        connections.put(emitter,new Connection(email,team,session,cursor));
        try { emitter.send(SseEmitter.event().name("ready").data("connected")); }
        catch(IOException ex) { connections.remove(emitter); throw ex; }
        return emitter;
    }
    private boolean authenticated(Connection c) {
        try {
            Object context=c.session.getAttribute("SPRING_SECURITY_CONTEXT");
            return context instanceof SecurityContext security && security.getAuthentication()!=null && security.getAuthentication().isAuthenticated() && c.email.equals(security.getAuthentication().getName()) && chat.validSession(c.email,c.session);
        } catch(IllegalStateException ex) { return false; }
    }
    private void poll() {
        connections.forEach((emitter,c) -> {
            try {
                if(!authenticated(c)) { connections.remove(emitter); emitter.complete(); return; }
                var rows=chat.list(c.email,c.team,c.cursor,null);
                if(!rows.isEmpty()) {
                    c.cursor=((Number)rows.getLast().get("id")).longValue();
                    emitter.send(SseEmitter.event().name("messages").id(Long.toString(c.cursor)).data(rows));
                } else emitter.send(SseEmitter.event().comment("keepalive"));
            } catch(ResponseStatusException ex) { disconnect(emitter,true); }
            catch(Exception ex) { disconnect(emitter,false); }
        });
    }
    private void disconnect(SseEmitter emitter,boolean revoked) {
        connections.remove(emitter);
        if(revoked) {
            try { emitter.send(SseEmitter.event().name("access-revoked").data("팀 접근 권한이 종료되었습니다.")); }
            catch(Exception ignored) { /* Timeout may complete the emitter concurrently. */ }
        }
        try { emitter.complete(); } catch(RuntimeException ignored) { /* Never terminate polling for other connections. */ }
    }
    @PreDestroy void close() { timer.shutdownNow(); connections.keySet().forEach(SseEmitter::complete); connections.clear(); }
}
