package kr.ac.unilife.calendar;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="calendar_sync_run")
public class CalendarSyncRun {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="source_id",nullable=false) UniversityCalendarSource source;
 Instant startedAt,finishedAt;
 @Column(nullable=false,length=30) String status;
 int fetchedCount,createdCount,updatedCount;
 @Column(length=300) String errorSummary;
 public String getSchoolName(){return source.university.getName();} public Instant getStartedAt(){return startedAt;} public Instant getFinishedAt(){return finishedAt;} public int getFetchedCount(){return fetchedCount;}
 public String getStatus(){return status;} public int getCreatedCount(){return createdCount;} public int getUpdatedCount(){return updatedCount;} public String getErrorSummary(){return errorSummary;}
}
