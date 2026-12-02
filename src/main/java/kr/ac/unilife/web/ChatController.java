package kr.ac.unilife.web;

import java.io.IOException;
import java.security.Principal;
import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kr.ac.unilife.service.*;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Controller
public class ChatController {
    private final ChatService chat;
    private final ChatStreams streams;
    private final TeamService teams;
    public ChatController(ChatService chat,ChatStreams streams,TeamService teams) { this.chat=chat; this.streams=streams; this.teams=teams; }
    public record Message(@NotBlank @Size(max=2000) String body) {}
    @GetMapping("/teams/{id}/chat") String page(Principal p,@PathVariable Long id,Model m) {
        var rows=chat.list(p.getName(),id,null,null); m.addAttribute("messages",rows); m.addAttribute("team",teams.detail(p.getName(),id));
        m.addAttribute("hasMessages",!rows.isEmpty()); m.addAttribute("lastMessageId",rows.isEmpty()?0:rows.getLast().get("id")); m.addAttribute("pageTitle","팀 실시간 채팅"); return "chat";
    }
    @GetMapping("/teams/{id}/messages") @ResponseBody List<Map<String,Object>> list(Principal p,@PathVariable Long id,@RequestParam(required=false) Long after,@RequestParam(required=false) Long before) { return chat.list(p.getName(),id,after,before); }
    @PostMapping("/teams/{id}/messages") @ResponseBody ResponseEntity<Map<String,Object>> send(Principal p,@PathVariable Long id,@Valid @RequestBody Message message) { return ResponseEntity.status(HttpStatus.CREATED).body(chat.send(p.getName(),id,message.body())); }
    @PostMapping("/teams/{id}/chat") String sendForm(Principal p,@PathVariable Long id,@Valid @ModelAttribute Message message) { chat.send(p.getName(),id,message.body()); return "redirect:/teams/"+id+"/chat"; }
    @GetMapping(value="/teams/{id}/events",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter events(Principal p,@PathVariable Long id,@RequestParam(defaultValue="0") Long after,@RequestHeader(value="Last-Event-ID",required=false) String lastId,HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control","no-store, no-transform");
        response.setHeader("X-Accel-Buffering","no");
        long cursor=after;
        if(lastId!=null) try { cursor=Long.parseLong(lastId); } catch(NumberFormatException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"메시지 조회 위치를 확인해 주세요."); }
        return streams.open(p.getName(),id,request.getSession(false),cursor);
    }
}
