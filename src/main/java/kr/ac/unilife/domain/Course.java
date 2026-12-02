package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="course", indexes=@Index(name="ix_course_owner_day", columnList="owner_id,dayOfWeek"))
public class Course {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser owner;
    @Column(nullable=false, length=120)
    private String title;
    @Column(nullable=false)
    private int dayOfWeek;
    @Column(nullable=false)
    private LocalTime startsAt;
    @Column(nullable=false)
    private LocalTime endsAt;
    @Column(nullable=false, length=120)
    private String location;
    public Course() {}
    public Long getId() { return id; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public LocalTime getStartsAt() { return startsAt; }
    public void setStartsAt(LocalTime startsAt) { this.startsAt = startsAt; }
    public LocalTime getEndsAt() { return endsAt; }
    public void setEndsAt(LocalTime endsAt) { this.endsAt = endsAt; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}
