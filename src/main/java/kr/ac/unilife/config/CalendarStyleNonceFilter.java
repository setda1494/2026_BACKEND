package kr.ac.unilife.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.web.filter.OncePerRequestFilter;

/** FullCalendar generates its own stylesheet; authorize it without allowing arbitrary inline styles. */
public class CalendarStyleNonceFilter extends OncePerRequestFilter {
    public static final String ATTRIBUTE="UNILIFE_CSP_STYLE_NONCE";
    private static final SecureRandom RANDOM=new SecureRandom();
    static String policy(HttpServletRequest request) {
        Object nonce=request.getAttribute(ATTRIBUTE);
        return "default-src 'self'; style-src 'self'"+(nonce==null?"":" 'nonce-"+nonce+"'")+"; script-src 'self'; img-src 'self' data:; object-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'";
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        if(request.getRequestURI().equals(request.getContextPath()+"/calendar")) {
            byte[] value=new byte[24];RANDOM.nextBytes(value);
            request.setAttribute(ATTRIBUTE,Base64.getEncoder().encodeToString(value));
        }
        chain.doFilter(request,response);
    }
}
