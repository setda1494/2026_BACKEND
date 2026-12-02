package kr.ac.unilife.service;

import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.time.*;
import java.util.*;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import kr.ac.unilife.config.AccountPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JwtLoginService {
    public static final String ISSUER="campus", AUDIENCE="campus-api";
    public static final long LIFETIME_SECONDS=900;
    private final AccountService accounts;
    private final Clock clock;
    private final AuthenticationManager authentication;
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder signatureDecoder;
    private final Map<String,Instant> revoked=new HashMap<>();
    private final Map<String,Attempt> attempts=new HashMap<>();
    private record Attempt(Instant start,int count) {}
    public record AccessToken(String accessToken,String tokenType,long expiresIn) {}

    public JwtLoginService(AccountService accounts,UserDetailsService users,PasswordEncoder passwords,Clock clock) {
        this.accounts=accounts;this.clock=clock;
        var provider=new DaoAuthenticationProvider(users);provider.setPasswordEncoder(passwords);
        authentication=new ProviderManager(provider);
        // Process-local keys: restart invalidates tokens. Persistent/multi-node keys require a separate rollout.
        try {
            var generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);
            var pair=generator.generateKeyPair();
            var key=new RSAKey.Builder((RSAPublicKey)pair.getPublic()).privateKey((RSAPrivateKey)pair.getPrivate()).keyID(UUID.randomUUID().toString()).build();
            encoder=new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
            signatureDecoder=NimbusJwtDecoder.withPublicKey((RSAPublicKey)pair.getPublic()).signatureAlgorithm(SignatureAlgorithm.RS256).build();
            var time=new JwtTimestampValidator(Duration.ZERO);time.setClock(clock);
            signatureDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(time,new JwtIssuerValidator(ISSUER),jwt ->
                jwt.getAudience().contains(AUDIENCE)?OAuth2TokenValidatorResult.success():invalid()));
        } catch(GeneralSecurityException ex) { throw new IllegalStateException("JWT 서명 키 초기화 실패",ex); }
    }
    public AccessToken login(String email,String password,String remoteAddress) {
        limit(remoteAddress); if(password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new BadCredentialsException("인증 실패");
        var result=authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email,password));
        var principal=(AccountPrincipal)result.getPrincipal();Instant now=clock.instant();
        var claims=JwtClaimsSet.builder().issuer(ISSUER).subject(principal.getUsername()).audience(List.of(AUDIENCE))
            .issuedAt(now).notBefore(now).expiresAt(now.plusSeconds(LIFETIME_SECONDS)).id(UUID.randomUUID().toString())
            .claim("credentialVersion",principal.getCredentialVersion()).build();
        var token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(),claims));
        return new AccessToken(token.getTokenValue(),"Bearer",LIFETIME_SECONDS);
    }
    public Jwt decode(String value) {
        Jwt jwt=signatureDecoder.decode(value);
        if(jwt.getSubject()==null||jwt.getId()==null||jwt.getExpiresAt()==null||jwt.getIssuedAt()==null
            ||jwt.getIssuedAt().isAfter(clock.instant())||isRevoked(jwt.getId())) throw new BadJwtException("유효하지 않은 토큰");
        var version=jwt.getClaims().get("credentialVersion");
        try {
            if(!(version instanceof Number n)||n.longValue()!=accounts.current(jwt.getSubject()).getCredentialVersion())
                throw new BadJwtException("유효하지 않은 토큰");
        } catch(ResponseStatusException ex) { throw new BadJwtException("유효하지 않은 토큰"); }
        return jwt;
    }
    public synchronized void logout(Jwt jwt) {
        revoked.entrySet().removeIf(e -> !e.getValue().isAfter(clock.instant()));
        if(!revoked.containsKey(jwt.getId())&&revoked.size()>=10000)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"잠시 후 다시 시도해 주세요.");
        revoked.put(jwt.getId(),jwt.getExpiresAt());
    }
    private synchronized boolean isRevoked(String id) { return revoked.containsKey(id); }
    private synchronized void limit(String address) {
        Instant now=clock.instant();attempts.entrySet().removeIf(e -> !e.getValue().start().plusSeconds(900).isAfter(now));
        Attempt prior=attempts.get(address);
        if((prior==null&&attempts.size()>=10000)||(prior!=null&&prior.count()>=30))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"로그인 요청이 많습니다. 잠시 후 다시 시도해 주세요.");
        attempts.put(address,new Attempt(prior==null?now:prior.start(),prior==null?1:prior.count()+1));
    }
    private static OAuth2TokenValidatorResult invalid() { return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token")); }
}
