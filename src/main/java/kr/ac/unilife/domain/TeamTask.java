package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="team_task", indexes=@Index(name="ix_task_team_due",columnList="team_id,dueDate"))
public class TeamTask {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private Team team;
    @ManyToOne(fetch=FetchType.LAZY)
    private AppUser assignee;
    @Column(nullable=false, length=120)
    private String title;
    @Column(nullable=false)
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Priority priority;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Progress status;
    public TeamTask() {}
    public Long getId() { return id; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public AppUser getAssignee() { return assignee; }
    public void setAssignee(AppUser assignee) { this.assignee = assignee; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Progress getStatus() { return status; }
    public void setStatus(Progress status) { this.status = status; }
}
