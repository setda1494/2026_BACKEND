package kr.ac.unilife.service;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecoveryService {
    private final UserRepository users;
    private final RecoveryRepository recoveries;
    private final PasswordEncoder encoder;
    private final RecoveryMailer mail;
    private final RecoveryRateLimiter rate;
    private final Clock clock;
    private final TransactionTemplate tx;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entities;
    private final SecureRandom random=new SecureRandom();
    private record Delivery(String email,String token,String hash,Long userId) {}
    public RecoveryService(UserRepository users,RecoveryRepository recoveries,PasswordEncoder encoder,RecoveryMailer mail,RecoveryRateLimiter rate,Clock clock,PlatformTransactionManager transactions) {
        this.users=users; this.recoveries=recoveries; this.encoder=encoder; this.mail=mail; this.rate=rate; this.clock=clock; this.tx=new TransactionTemplate(transactions);
    }
    public boolean mailAvailable() { return mail.available(); }
    public boolean hasCode(String email) { return tx.execute(status -> users.findByEmail(normalize(email)).flatMap(u -> recoveries.findByUserId(u.getId())).map(r -> r.getRecoveryCodeHash()!=null).orElse(false)); }
    public String issueCode(String email,String password) {
        rate.check("settings:"+normalize(email));
        return tx.execute(status -> {
            AppUser user=users.findByEmail(normalize(email)).orElseThrow(RecoveryService::invalid); user=lockedUser(user.getId());
            if(password==null||password.length()>72||password.getBytes(StandardCharsets.UTF_8).length>72||!encoder.matches(password,user.getPasswordHash())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"현재 비밀번호를 확인해 주세요.");
            String code=secret(); AccountRecovery recovery=state(user); recovery.setRecoveryCodeHash(hash(code)); clearLink(recovery); recoveries.saveAndFlush(recovery); return code;
        });
    }
    public String findEmail(String code,String ip) {
        rate.check("public:"+ip);
        return tx.execute(status -> recoveries.findByRecoveryCodeHash(hashCode(code)).map(r -> r.getUser().getEmail()).orElseThrow(RecoveryService::invalid));
    }
    public void resetWithCode(String code,String password,String confirm,String ip) { rate.check("public:"+ip); reset(code,password,confirm,false); }
    public void resetWithLink(String token,String password,String confirm,String ip) { rate.check("public:"+ip); reset(token,password,confirm,true); }
    private void reset(String secret,String password,String confirm,boolean link) {
        AccountService.validatePassword(password);
        if(!password.equals(confirm)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"새 비밀번호와 확인 값이 일치하지 않습니다.");
        String key=hashCode(secret);
        tx.executeWithoutResult(status -> {
            AccountRecovery found=(link?recoveries.findByResetTokenHash(key):recoveries.findByRecoveryCodeHash(key)).orElseThrow(RecoveryService::invalid);
            AppUser user=lockedUser(found.getUser().getId());
            AccountRecovery current=recoveries.findByUserId(user.getId()).orElseThrow(RecoveryService::invalid);
            entities.refresh(current);
            if(link) {
                if(!key.equals(current.getResetTokenHash())||current.getResetExpiresAt()==null||!current.getResetExpiresAt().isAfter(clock.instant())) throw invalid();
            } else if(!key.equals(current.getRecoveryCodeHash())) throw invalid();
            user.setPasswordHash(encoder.encode(password)); user.setCredentialVersion(user.getCredentialVersion()+1);
            current.setRecoveryCodeHash(null); clearLink(current); recoveries.saveAndFlush(current);
        });
    }
    public void requestEmail(String email,String ip) {
        rate.check("public:"+ip); String address=normalize(email); rate.check("email:"+hash(address),3);
        if(!mail.available()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"이메일 발송이 아직 설정되지 않았습니다. 복구 코드를 사용하거나 운영자에게 메일 설정을 요청하세요.");
        Delivery delivery=tx.execute(status -> {
            AppUser found=users.findByEmail(address).orElse(null); if(found==null) return null;
            AppUser user=lockedUser(found.getId()); String token=secret(); AccountRecovery recovery=state(user);
            recovery.setResetTokenHash(hash(token)); recovery.setResetExpiresAt(clock.instant().plusSeconds(600)); recoveries.saveAndFlush(recovery);
            return new Delivery(user.getEmail(),token,hash(token),user.getId());
        });
        try {
            mail.enqueue(() -> {
                if(delivery==null) return;
                try { mail.send(delivery.email(),delivery.token()); }
                catch(RuntimeException ex) { discard(delivery); LoggerFactory.getLogger(RecoveryService.class).warn("Recovery email delivery failed; check SMTP settings ({})",ex.getClass().getSimpleName()); }
            });
        } catch(RuntimeException ex) { if(delivery!=null) discard(delivery); throw ex; }
    }
    private void discard(Delivery delivery) {
        tx.executeWithoutResult(status -> { users.lockById(delivery.userId()); recoveries.findByUserId(delivery.userId()).filter(r -> delivery.hash().equals(r.getResetTokenHash())).ifPresent(this::clearLink); });
    }
    private AppUser lockedUser(Long id) { AppUser user=users.lockById(id).orElseThrow(RecoveryService::invalid); entities.refresh(user); return user; }
    private AccountRecovery state(AppUser user) { return recoveries.findByUserId(user.getId()).orElseGet(() -> { AccountRecovery r=new AccountRecovery(); r.setUser(user); return r; }); }
    private void clearLink(AccountRecovery r) { r.setResetTokenHash(null); r.setResetExpiresAt(null); }
    private String secret() { byte[] bytes=new byte[32]; random.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private String hashCode(String value) { if(value==null||!value.strip().matches("[A-Za-z0-9_-]{43}")) throw invalid(); return hash(value.strip()); }
    private String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private String hash(String value) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); } }
    private static ResponseStatusException invalid() { return new ResponseStatusException(HttpStatus.BAD_REQUEST,"복구 코드 또는 재설정 링크가 올바르지 않거나 만료되었습니다."); }
}
