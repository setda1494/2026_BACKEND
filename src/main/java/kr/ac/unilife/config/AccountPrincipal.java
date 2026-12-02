package kr.ac.unilife.config;

import java.util.List;
import kr.ac.unilife.domain.AppUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class AccountPrincipal extends User {
    private static final long serialVersionUID=1L;
    private final long credentialVersion;
    public AccountPrincipal(AppUser user) {
        super(user.getEmail(),user.getPasswordHash(),List.of(new SimpleGrantedAuthority("ROLE_USER")));
        credentialVersion=user.getCredentialVersion();
    }
    public long getCredentialVersion() { return credentialVersion; }
}
