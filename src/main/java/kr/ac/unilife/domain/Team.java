package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="team")
public class Team {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser owner;
    @Column(nullable=false, unique=true, length=32)
    private String inviteCode;
    @Column(nullable=false, length=120)
    private String name;
    @Column(nullable=false)
    private LocalDate deadline;
    @Column(nullable=false, length=2000)
    private String description;
    public Team() {}
    public Long getId() { return id; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
    public String getInviteCode() { return inviteCode; }
    public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
