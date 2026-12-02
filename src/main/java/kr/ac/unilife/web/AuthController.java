package kr.ac.unilife.web;

import java.security.Principal;
import jakarta.validation.Valid;
import kr.ac.unilife.service.AccountService;
import kr.ac.unilife.service.UniversityCatalogService;
import kr.ac.unilife.domain.University;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
    private final AccountService accounts;
    private final UniversityCatalogService universities;
    public AuthController(AccountService accounts,UniversityCatalogService universities) { this.accounts=accounts; this.universities=universities; }
    @GetMapping("/login") String login(Model m) { m.addAttribute("pageTitle","로그인"); return "login"; }
    @GetMapping("/register") String register(Model m) { m.addAttribute("pageTitle","회원가입"); schoolOptions(m,null); return "register"; }
    @PostMapping("/register") String register(@Valid @ModelAttribute Forms.Register form) {
        accounts.register(form); return "redirect:/login?registered";
    }
    @GetMapping("/profile") String profile(Principal p,Model m) { var account=accounts.current(p.getName()); m.addAttribute("account",account); schoolOptions(m,account.getUniversity()); m.addAttribute("pageTitle","설정"); return "profile"; }
    @PostMapping("/profile") String profile(Principal p,@Valid @ModelAttribute Forms.Profile form) { accounts.updateProfile(p.getName(),form); return "redirect:/profile?saved"; }
    private void schoolOptions(Model model,University selected) {
        List<University> options=new ArrayList<>(universities.search(""));
        if(selected!=null && options.stream().noneMatch(u -> u.getId().equals(selected.getId()))) options.add(0,selected);
        model.addAttribute("universityOptions",options.stream().map(u -> Map.of("id",u.getId(),"label",u.getDisplayName()+" · "+u.getCalendarSupportLabel(),"selected",selected!=null&&u.getId().equals(selected.getId()))).toList());
    }
}
