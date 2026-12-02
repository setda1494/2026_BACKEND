package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="work_item", indexes=@Index(name="ix_item_owner_due", columnList="owner_id,dueAt"))
public class WorkItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser owner;
    @ManyToOne(fetch=FetchType.LAZY)
    private Course course;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Kind kind;
    @Column(nullable=false, length=120)
    private String title;
    @Column(nullable=false)
    private LocalDateTime dueAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Priority priority;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Progress status;
    @Column(nullable=false, length=2000)
    private String notes;
    public WorkItem() {}
    public Long getId() { return id; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public Kind getKind() { return kind; }
    public void setKind(Kind kind) { this.kind = kind; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDateTime getDueAt() { return dueAt; }
    public void setDueAt(LocalDateTime dueAt) { this.dueAt = dueAt; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Progress getStatus() { return status; }
    public void setStatus(Progress status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
