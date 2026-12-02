package kr.ac.unilife.web;

import java.security.Principal;
import kr.ac.unilife.service.RecommendationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class RecommendationController {
    private final RecommendationService recommendations;
    public RecommendationController(RecommendationService recommendations) { this.recommendations=recommendations; }
    @GetMapping("/recommendations") String page(Principal p,Model m) { prepare(p,m); return "recommendations"; }
    @PostMapping("/recommendations") String generate(Principal p,Model m) { m.addAttribute("result",recommendations.generate(p.getName())); prepare(p,m); return "recommendations"; }
    private void prepare(Principal p,Model m) { m.addAttribute("inputs",recommendations.inputs(p.getName())); m.addAttribute("pageTitle","로컬 AI 학습 추천"); }
}
