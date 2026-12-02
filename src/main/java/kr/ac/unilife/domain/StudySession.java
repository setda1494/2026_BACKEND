package kr.ac.unilife.domain;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="study_session",indexes=@Index(columnList="owner_id,startsAt"))
public class StudySession {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(nullable=false) private AppUser owner;
 @ManyToOne(fetch=FetchType.LAZY) private WorkItem item;
 @Column(nullable=false,length=120) private String title;
 @Column(nullable=false) private LocalDateTime startsAt,endsAt;
 private boolean done;
 public Long getId(){return id;} public AppUser getOwner(){return owner;} public void setOwner(AppUser v){owner=v;}
 public WorkItem getItem(){return item;} public void setItem(WorkItem v){item=v;}
 public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public LocalDateTime getStartsAt(){return startsAt;} public void setStartsAt(LocalDateTime v){startsAt=v;}
 public LocalDateTime getEndsAt(){return endsAt;} public void setEndsAt(LocalDateTime v){endsAt=v;}
 public boolean isDone(){return done;} public void setDone(boolean v){done=v;}
}
