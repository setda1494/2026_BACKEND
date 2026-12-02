package kr.ac.unilife.calendar;
import jakarta.persistence.*;
import java.time.*;
import kr.ac.unilife.domain.University;
@Entity @Table(name="university_calendar_source",uniqueConstraints=@UniqueConstraint(columnNames={"university_id","sourceIdentifier"}))
public class UniversityCalendarSource {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="university_id",nullable=false) University university;
 @Column(nullable=false,length=30) String providerType;
 @Column(nullable=false,length=500) String sourceUrl;
 @Column(nullable=false,length=100) String sourceIdentifier;
 boolean enabled;
 Instant lastSuccessfulSyncAt,lastAttemptAt;
 @Column(nullable=false,length=30) String syncStatus="PENDING";
 public Long getId(){return id;} public University getUniversity(){return university;} public Instant getLastSuccessfulSyncAt(){return lastSuccessfulSyncAt;} public String getSyncStatus(){return syncStatus;} public boolean isEnabled(){return enabled;}
}
