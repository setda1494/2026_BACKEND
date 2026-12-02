package kr.ac.unilife.calendar;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="academic_change",indexes=@Index(columnList="universityId,changedAt"))
public class AcademicChange {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false) Long universityId,eventId;
 @Column(nullable=false,length=20) String kind;
 @Column(nullable=false,length=500) String title;
 @Column(nullable=false,length=4000) String beforeText,afterText;
 @Column(nullable=false,length=500) String sourceUrl;
 @Column(nullable=false) Instant changedAt;
 public Long getId(){return id;}
}
