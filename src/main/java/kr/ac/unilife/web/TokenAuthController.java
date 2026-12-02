package kr.ac.unilife.web;

import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kr.ac.unilife.service.JwtLoginService;
import org.springframework.http.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class TokenAuthController {
    private final JwtLoginService tokens;
    public TokenAuthController(JwtLoginService tokens) { this.tokens=tokens; }
    public record Login(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=72) String password) {
        public Login { email=email==null?null:email.strip().toLowerCase(Locale.ROOT); }
    }
    @PostMapping(value="/login",consumes=MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<?> login(@Valid @RequestBody Login form,HttpServletRequest request) {
        try { return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tokens.login(form.email(),form.password(),request.getRemoteAddr())); }
        catch(AuthenticationException ex) { return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).body(Map.of("error","invalid_credentials")); }
    }
    @GetMapping("/me")
    Map<String,Object> me(JwtAuthenticationToken auth) { return Map.of("email",auth.getName(),"authentication","JWT"); }
    @PostMapping("/logout")
    ResponseEntity<Void> logout(JwtAuthenticationToken auth) { tokens.logout(auth.getToken());return ResponseEntity.noContent().build(); }
}
