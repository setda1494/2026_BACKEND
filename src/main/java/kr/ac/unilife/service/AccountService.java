package kr.ac.unilife.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.web.Forms;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AccountService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final UniversityCatalogService universities;
    public AccountService(UserRepository users, PasswordEncoder encoder, UniversityCatalogService universities) { this.users=users; this.encoder=encoder; this.universities=universities; }
    public void register(Forms.Register form) {
        if(users.existsByEmail(form.email())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"이미 가입한 이메일입니다.");
        validatePassword(form.password());
        University university=universities.selection(form.universityId());
        AppUser user=new AppUser(); user.setEmail(form.email()); user.setName(form.name()); user.setPasswordHash(encoder.encode(form.password()));
        user.setUniversity(university);
        users.saveAndFlush(user);
    }
    @Transactional(readOnly=true)
    public AppUser current(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"다시 로그인해 주세요."));
    }
    public static void validatePassword(String value) {
        if(value==null||value.length()<10||value.length()>72||value.getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"비밀번호는 10자 이상, UTF-8 기준 72바이트 이하여야 합니다.");
    }
    @Transactional(readOnly=true) public boolean validSession(String email,jakarta.servlet.http.HttpSession session) {
        AppUser user=current(email);
        Object version=session.getAttribute("UNILIFE_CREDENTIAL_VERSION");
        if(version==null) { session.setAttribute("UNILIFE_CREDENTIAL_VERSION",user.getCredentialVersion()); return true; }
        return version instanceof Number number && number.longValue()==user.getCredentialVersion();
    }
    public void updateProfile(String email, Forms.Profile form) {
        University university=universities.selection(form.universityId());
        AppUser user=current(email); user.setName(form.name()); user.setUniversity(university);
    }
}
