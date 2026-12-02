package kr.ac.unilife.config;

import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import kr.ac.unilife.service.AccountService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class CredentialVersionFilter extends OncePerRequestFilter {
    private final AccountService accounts;
    public CredentialVersionFilter(AccountService accounts) { this.accounts=accounts; }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication!=null&&authentication.isAuthenticated()&&!(authentication instanceof AnonymousAuthenticationToken)) {
            if(!accounts.validSession(authentication.getName(),request.getSession())) {
                request.getSession().invalidate(); SecurityContextHolder.clearContext(); response.sendRedirect("/login?passwordReset"); return;
            }
        }
        chain.doFilter(request,response);
    }
}
