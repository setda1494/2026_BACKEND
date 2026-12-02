package kr.ac.unilife.domain;
import jakarta.persistence.*;
@Entity @Table(name="user_preferences")
public class UserPreferences {
 @Id private Long id;
 private int leadDays=3;
 @Column(nullable=false,length=160) private String widgets="courses,urgent,assignments,todos,exams,school,events,teams,weather,study";
 private boolean deadlineNotices=true,teamNotices=true,studyNotices=true,academicNotices=true;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public int getLeadDays(){return leadDays;} public void setLeadDays(int v){leadDays=v;}
 public String getWidgets(){return widgets;} public void setWidgets(String v){widgets=v;}
 public boolean isDeadlineNotices(){return deadlineNotices;} public void setDeadlineNotices(boolean v){deadlineNotices=v;}
 public boolean isTeamNotices(){return teamNotices;} public void setTeamNotices(boolean v){teamNotices=v;}
 public boolean isStudyNotices(){return studyNotices;} public void setStudyNotices(boolean v){studyNotices=v;}
 public boolean isAcademicNotices(){return academicNotices;} public void setAcademicNotices(boolean v){academicNotices=v;}
}
