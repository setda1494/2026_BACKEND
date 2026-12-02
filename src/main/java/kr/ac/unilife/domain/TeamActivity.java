package kr.ac.unilife.domain;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="team_activity",indexes=@Index(columnList="team_id,id"))
public class TeamActivity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(nullable=false) private Team team;
 private Long taskId;
 @Column(nullable=false,length=50) private String actor;
 @Column(nullable=false,length=120) private String taskTitle;
 @Column(nullable=false,length=20) private String kind;
 @Column(nullable=false,length=2000) private String body;
 @Column(nullable=false) private Instant createdAt;
 public TeamActivity(){}
 public TeamActivity(Team t,TeamTask task,String actor,String kind,String body,Instant at){team=t;taskId=task.getId();taskTitle=task.getTitle();this.actor=actor;this.kind=kind;this.body=body;createdAt=at;}
 public Long getTaskId(){return taskId;}public String getActor(){return actor;}public String getTaskTitle(){return taskTitle;}public String getKind(){return kind;}public String getBody(){return body;}public Instant getCreatedAt(){return createdAt;}
}
