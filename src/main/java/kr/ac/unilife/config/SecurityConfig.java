package kr.ac.unilife.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import kr.ac.unilife.domain.UserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Locale;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
            .map(AccountPrincipal::new)
            .orElseThrow(() -> new UsernameNotFoundException("계정을 찾을 수 없습니다."));
    }
    @Bean SecurityFilterChain security(HttpSecurity http,kr.ac.unilife.service.AccountService accounts) throws Exception {
        return http.authorizeHttpRequests(a -> a.requestMatchers(org.springframework.http.HttpMethod.GET,"/api/universities","/favicon.ico").permitAll().requestMatchers(org.springframework.http.HttpMethod.HEAD,"/favicon.ico").permitAll().requestMatchers("/login", "/register", "/account/**", "/css/**", "/js/**", "/error",
                "/images/backgrounds/campus-glass-light.webp", "/images/backgrounds/campus-glass-dark.webp").permitAll().anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login").successHandler((request,response,authentication) -> {
                request.getSession().setAttribute("UNILIFE_CREDENTIAL_VERSION",((AccountPrincipal)authentication.getPrincipal()).getCredentialVersion()); response.sendRedirect("/");
            }).failureUrl("/login?error"))
            .addFilterBefore(new CalendarStyleNonceFilter(),org.springframework.security.web.header.HeaderWriterFilter.class)
            .addFilterAfter(new CredentialVersionFilter(accounts),org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
            .logout(l -> l.logoutSuccessUrl("/login?logout"))
            .headers(h -> h.referrerPolicy(r -> r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)).addHeaderWriter((request,response)->response.setHeader("Content-Security-Policy",CalendarStyleNonceFilter.policy(request))))
            .build();
    }
}
