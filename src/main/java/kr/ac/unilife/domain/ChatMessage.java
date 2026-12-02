package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="chat_message", indexes=@Index(name="ix_chat_team_id",columnList="team_id,id"))
public class ChatMessage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private Team team;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser sender;
    @Column(nullable=false,length=2000)
    private String body;
    @Column(nullable=false)
    private LocalDateTime sentAt;
    public ChatMessage() {}
    public Long getId() { return id; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public AppUser getSender() { return sender; }
    public void setSender(AppUser sender) { this.sender = sender; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
