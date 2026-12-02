package kr.ac.unilife.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import kr.ac.unilife.service.AccountService;
import kr.ac.unilife.service.NotificationService;

@ControllerAdvice
public class ViewAdvice {
    private final AccountService accounts;
    private final NotificationService notifications;private final kr.ac.unilife.service.OperationsService ops;
    public ViewAdvice(AccountService accounts,NotificationService notifications,kr.ac.unilife.service.OperationsService ops) { this.accounts=accounts; this.notifications=notifications;this.ops=ops; }
    @ModelAttribute void common(HttpServletRequest request, Model model) {
        CsrfToken csrf = (CsrfToken) request.getAttribute("_csrf");
        if(csrf!=null) { model.addAttribute("csrfParameter",csrf.getParameterName()); model.addAttribute("csrfToken",csrf.getToken()); }
        boolean signedIn=request.getUserPrincipal()!=null;
        model.addAttribute("signedIn",signedIn);
        model.addAttribute("calendarStyleNonce",java.util.Objects.toString(request.getAttribute(kr.ac.unilife.config.CalendarStyleNonceFilter.ATTRIBUTE),""));
        if(signedIn) {
            model.addAttribute("operationsAllowed",ops.allowed(request.getUserPrincipal().getName()));
            model.addAttribute("viewerName",accounts.current(request.getUserPrincipal().getName()).getName());
            model.addAttribute("unreadNotifications",notifications.feed(request.getUserPrincipal().getName()).get("unread"));
        }
        model.addAttribute("pageTitle","대학생활");
        for(String flag:new String[]{"error","logout","registered","saved","passwordReset"}) model.addAttribute(flag+"Flag",request.getParameterMap().containsKey(flag));
        model.addAttribute("loginError",request.getParameterMap().containsKey("error"));
        model.addAttribute("loggedOut",request.getParameterMap().containsKey("logout"));
    }
}
