package kr.ac.unilife.service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import kr.ac.unilife.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly=true)
public class ChatService {
    private final AccountService accounts;
    private final TeamService teams;
    private final ChatRepository messages;
    private final Clock clock;
    public ChatService(AccountService accounts,TeamService teams,ChatRepository messages,Clock clock) {
        this.accounts=accounts; this.teams=teams; this.messages=messages; this.clock=clock;
    }
    public boolean validSession(String email,jakarta.servlet.http.HttpSession session) { return accounts.validSession(email,session); }
    public List<Map<String,Object>> list(String email,Long teamId,Long after,Long before) {
        AppUser user=accounts.current(email); teams.memberTeam(teamId,user);
        if((after!=null&&after<0)||(before!=null&&before<1)||(after!=null&&before!=null)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"메시지 조회 위치를 확인해 주세요.");
        List<ChatMessage> rows;
        if(after!=null) rows=messages.findTop50ByTeamIdAndIdGreaterThanOrderByIdAsc(teamId,after);
        else { rows=before==null?messages.findTop50ByTeamIdOrderByIdDesc(teamId):messages.findTop50ByTeamIdAndIdLessThanOrderByIdDesc(teamId,before); rows=new ArrayList<>(rows); Collections.reverse(rows); }
        return rows.stream().map(message -> view(message,user.getId())).toList();
    }
    @Transactional public Map<String,Object> send(String email,Long teamId,String body) {
        AppUser user=accounts.current(email); Team team=teams.writableTeam(teamId,user);
        if(body==null||body.isBlank()||body.length()>2000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"메시지는 1~2000자로 입력해 주세요.");
        ChatMessage m=new ChatMessage(); m.setTeam(team); m.setSender(user); m.setBody(body.strip()); m.setSentAt(LocalDateTime.now(clock)); messages.saveAndFlush(m); return view(m,user.getId());
    }
    private Map<String,Object> view(ChatMessage m,Long viewer) {
        return Views.map("id",m.getId(),"body",m.getBody(),"senderName",m.getSender().getName(),"mine",m.getSender().getId().equals(viewer),"sentAt",m.getSentAt().toString(),"timeLabel",m.getSentAt().format(DateTimeFormatter.ofPattern("MM.dd HH:mm")));
    }
}
