package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Set;

@Entity
@Table(name="university")
public class University {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true,length=150) private String catalogKey;
    @Column(length=100) private String officialCode;
    @Column(nullable=false,length=200) private String name;
    @Column(nullable=false,length=150) private String campusName;
    @Column(nullable=false,length=100) private String region;
    @Column(length=10) private String schoolType;
    @Column(nullable=false,length=1000) private String officialWebsite;
    @Column(length=1000) private String calendarSourceUrl;
    @Column(nullable=false,length=20) private String calendarSupportStatus="PENDING";
    @Column(nullable=false,updatable=false) private Instant createdAt;
    @Column(nullable=false) private Instant updatedAt;
    protected University() {}
    public University(String catalogKey,String officialCode,String name,String campusName,String region,String officialWebsite,String calendarSourceUrl) {
        this.catalogKey=catalogKey; this.officialCode=officialCode; this.name=name; this.campusName=campusName; this.region=region; this.officialWebsite=officialWebsite; this.calendarSourceUrl=calendarSourceUrl;
    }
    public void updateCatalogDetails(String officialCode,String name,String campusName,String region,String officialWebsite,String calendarSourceUrl) {
        this.officialCode=officialCode; this.name=name; this.campusName=campusName; this.region=region; this.officialWebsite=officialWebsite;
        if(calendarSourceUrl!=null) this.calendarSourceUrl=calendarSourceUrl;
    }
    @PrePersist void create() { createdAt=Instant.now(); updatedAt=createdAt; }
    @PreUpdate void update() { updatedAt=Instant.now(); }
    public Long getId() { return id; }
    public String getCatalogKey() { return catalogKey; }
    public String getOfficialCode() { return officialCode; }
    public String getName() { return name; }
    public String getCampusName() { return campusName; }
    public String getRegion() { return region; }
    public String getSchoolType() { return schoolType; }
    public void setSchoolType(String schoolType) {
        if(schoolType!=null && !Set.of("UNIV","COLLEGE").contains(schoolType)) throw new IllegalArgumentException("Unknown school type");
        this.schoolType=schoolType;
    }
    public String getOfficialWebsite() { return officialWebsite; }
    public boolean getHasOfficialWebsite() {
        if(officialWebsite==null || officialWebsite.isBlank()) return false;
        try {
            java.net.URI uri=java.net.URI.create(officialWebsite);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null && uri.getUserInfo()==null;
        } catch(IllegalArgumentException ignored) { return false; }
    }
    public String getCalendarSourceUrl() { return calendarSourceUrl; }
    public String getCalendarSupportStatus() { return calendarSupportStatus; }
    public void setCalendarSupportStatus(String status) {
        if(!Set.of("ACTIVE","DEGRADED","MANUAL_ONLY","PENDING","DISABLED").contains(status)) throw new IllegalArgumentException("Unknown calendar support status");
        calendarSupportStatus=status;
    }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getDisplayName() { return name+" · "+campusName+" · "+region; }
    public String getCalendarSupportLabel() {
        return switch(calendarSupportStatus) {
            case "ACTIVE" -> "자동 연동 정상"; case "DEGRADED" -> "연동 오류 · 기존 일정 표시";
            case "MANUAL_ONLY" -> "공식 자동 연동 미지원"; case "DISABLED" -> "자동 연동 중단";
            default -> "연동 조사 중";
        };
    }
}
