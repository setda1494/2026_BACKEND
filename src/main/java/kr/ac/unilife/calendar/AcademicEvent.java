package kr.ac.unilife.calendar;
import jakarta.persistence.*;
import java.time.*;
import kr.ac.unilife.domain.University;
@Entity @Table(name="academic_event",uniqueConstraints=@UniqueConstraint(columnNames={"source_id","externalKey"}),indexes=@Index(name="ix_academic_university_date",columnList="university_id,startDate,endDate"))
public class AcademicEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="university_id",nullable=false) University university;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="source_id",nullable=false) UniversityCalendarSource source;
 @Column(nullable=false,length=100) String externalKey;
 @Column(nullable=false,length=500) String title;
 @Column(nullable=false,length=2000) String description="";
 @Column(nullable=false) LocalDate startDate,endDate;
 LocalTime startTime,endTime;
 boolean allDay;
 @Column(nullable=false,length=30) String category="ACADEMIC";
 @Column(nullable=false,length=500) String sourceUrl;
 @Column(nullable=false,length=64) String contentHash;
 @Column(nullable=false,length=30) String status="ACTIVE";
 Instant lastSeenAt,updatedAt;
 public Long getId(){return id;} public String getTitle(){return title;} public LocalDate getStartDate(){return startDate;} public LocalDate getEndDate(){return endDate;} public String getContentHash(){return contentHash;} public Instant getLastSeenAt(){return lastSeenAt;}
}
