package kr.ac.unilife.web;

import java.security.Principal;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kr.ac.unilife.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class NotificationController {
    private final NotificationService notifications;
    public NotificationController(NotificationService notifications) { this.notifications=notifications; }
    public record Read(@NotBlank @Size(max=180) String key) {}
    @GetMapping("/notifications") String list(Principal p,Model m,@RequestParam(defaultValue="all") String type,@RequestParam(defaultValue="false") boolean unread) { if(!java.util.Set.of("all","deadline","team","study","academic").contains(type))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"알림 유형을 확인해 주세요.");m.addAttribute("filterType",type);m.addAttribute("onlyUnread",unread); m.addAttribute("notifications",notifications.list(p.getName()).stream().filter(n->type.equals("all")||type.equals(n.get("type"))).filter(n->!unread||!Boolean.TRUE.equals(n.get("read"))).toList()); m.addAttribute("pageTitle","알림"); return "notifications"; }
    @GetMapping("/notifications/feed") @ResponseBody Map<String,Object> feed(Principal p) { return notifications.feed(p.getName()); }
    @PostMapping("/notifications/read") String read(Principal p,@Valid @ModelAttribute Read form) { notifications.markRead(p.getName(),form.key()); return "redirect:/notifications"; }
    @PostMapping("/notifications/read-all") String all(Principal p) { notifications.markAllRead(p.getName()); return "redirect:/notifications"; }
}
