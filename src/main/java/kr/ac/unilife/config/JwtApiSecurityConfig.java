package kr.ac.unilife.config;

import kr.ac.unilife.service.JwtLoginService;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;

@Configuration
public class JwtApiSecurityConfig {
    @Bean @Order(1)
    SecurityFilterChain jwtApiSecurity(HttpSecurity http,JwtLoginService tokens) throws Exception {
        return http.securityMatcher(request -> {
                String path=request.getRequestURI().substring(request.getContextPath().length());
                return path.startsWith("/api/auth/") || (path.startsWith("/api/")&&request.getHeader("Authorization")!=null);
            })
            .authorizeHttpRequests(a -> a.requestMatchers(HttpMethod.POST,"/api/auth/login").permitAll().anyRequest().authenticated())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .securityContext(s -> s.securityContextRepository(new NullSecurityContextRepository()))
            .requestCache(c -> c.disable())
            // Only this header-based JWT chain ignores CSRF; the existing browser chain keeps its protection.
            .csrf(c -> c.disable())
            .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(tokens::decode)))
            .build();
    }
}
