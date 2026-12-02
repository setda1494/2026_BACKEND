package kr.ac.unilife;

import java.time.*;
import java.util.*;
import kr.ac.unilife.config.AccountPrincipal;
import kr.ac.unilife.domain.AppUser;
import kr.ac.unilife.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtLifetimeTest {
    @Test void expirationRestartAndLogoutRejectPreviouslyValidTokens() {
        var clock=new MutableClock();var accounts=mock(AccountService.class);var encoder=new BCryptPasswordEncoder();
        var user=new AppUser();user.setEmail("test@example.com");user.setPasswordHash(encoder.encode("TestOnlyPass42!"));
        when(accounts.current("test@example.com")).thenReturn(user);
        UserDetailsService users=email -> new AccountPrincipal(user);
        var service=new JwtLoginService(accounts,users,encoder,clock);
        var first=service.login("test@example.com","TestOnlyPass42!","test").accessToken();
        assertThat(service.decode(first).getAudience()).containsExactly(JwtLoginService.AUDIENCE);
        var restarted=new JwtLoginService(accounts,users,encoder,clock);
        assertThatThrownBy(()->restarted.decode(first)).isInstanceOf(JwtException.class);
        service.logout(service.decode(first));assertThatThrownBy(()->service.decode(first)).isInstanceOf(JwtException.class);
        var second=service.login("test@example.com","TestOnlyPass42!","test").accessToken();
        clock.current=clock.current.plusSeconds(901);assertThatThrownBy(()->service.decode(second)).isInstanceOf(JwtException.class);
    }
    private static class MutableClock extends Clock {
        Instant current=Instant.now();
        @Override public ZoneId getZone(){return ZoneOffset.UTC;}
        @Override public Clock withZone(ZoneId zone){return this;}
        @Override public Instant instant(){return current;}
    }
}
