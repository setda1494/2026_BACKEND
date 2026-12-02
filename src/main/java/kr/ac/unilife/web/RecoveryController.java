package kr.ac.unilife.web;

import java.security.Principal;
import java.util.Locale;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kr.ac.unilife.service.RecoveryService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class RecoveryController {
    private final RecoveryService recovery;
    public RecoveryController(RecoveryService recovery) { this.recovery=recovery; }
    public record CurrentPassword(@NotBlank @Size(max=72) String currentPassword) {}
    public record Code(@NotBlank @Size(max=100) String code) {}
    public record Email(@NotBlank @jakarta.validation.constraints.Email @Size(max=254) String email) {
        public Email { email=email==null?null:email.strip().toLowerCase(Locale.ROOT); }
    }
    public record Reset(@NotBlank @Size(max=100) String token,@NotBlank @Size(min=10,max=72) String password,@NotBlank @Size(max=72) String confirmPassword) {}
    public record CodeReset(@NotBlank @Size(max=100) String code,@NotBlank @Size(min=10,max=72) String password,@NotBlank @Size(max=72) String confirmPassword) {}
    @GetMapping("/profile/recovery") String settings(Principal p,Model m) { m.addAttribute("hasCode",recovery.hasCode(p.getName())); m.addAttribute("pageTitle","계정 복구 설정"); return "recovery-settings"; }
    @PostMapping("/profile/recovery") String issue(Principal p,@Valid @ModelAttribute CurrentPassword f,Model m) { m.addAttribute("recoveryCode",recovery.issueCode(p.getName(),f.currentPassword())); m.addAttribute("hasCode",true); m.addAttribute("pageTitle","복구 코드 보관"); return "recovery-settings"; }
    @GetMapping("/account/find-email") String find(Model m) { m.addAttribute("pageTitle","이메일 찾기"); return "find-email"; }
    @PostMapping("/account/find-email") String find(@Valid @ModelAttribute Code f,HttpServletRequest request,Model m) { m.addAttribute("foundEmail",recovery.findEmail(f.code(),request.getRemoteAddr())); m.addAttribute("pageTitle","이메일 찾기"); return "find-email"; }
    @GetMapping("/account/forgot-password") String forgot(Model m) { m.addAttribute("mailAvailable",recovery.mailAvailable()); m.addAttribute("pageTitle","비밀번호 찾기"); return "forgot-password"; }
    @PostMapping("/account/forgot-password") String forgot(@Valid @ModelAttribute Email f,HttpServletRequest request,Model m) {
        recovery.requestEmail(f.email(),request.getRemoteAddr()); m.addAttribute("requested",true); m.addAttribute("mailAvailable",recovery.mailAvailable()); m.addAttribute("pageTitle","비밀번호 재설정 요청"); return "forgot-password";
    }
    @GetMapping("/account/reset") String reset(Model m) { m.addAttribute("pageTitle","새 비밀번호 설정"); return "reset-password"; }
    @PostMapping("/account/reset") String reset(@Valid @ModelAttribute Reset f,HttpServletRequest request) { recovery.resetWithLink(f.token(),f.password(),f.confirmPassword(),request.getRemoteAddr()); return signedOut(request); }
    @GetMapping("/account/reset-with-code") String resetCode(Model m) { m.addAttribute("pageTitle","복구 코드로 비밀번호 재설정"); return "reset-code"; }
    @PostMapping("/account/reset-with-code") String resetCode(@Valid @ModelAttribute CodeReset f,HttpServletRequest request) { recovery.resetWithCode(f.code(),f.password(),f.confirmPassword(),request.getRemoteAddr()); return signedOut(request); }
    private String signedOut(HttpServletRequest request) { HttpSession session=request.getSession(false); if(session!=null) session.invalidate(); SecurityContextHolder.clearContext(); return "redirect:/login?passwordReset"; }
}
