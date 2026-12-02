package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="notification_receipt", uniqueConstraints=@UniqueConstraint(name="uk_notice_receipt",columnNames={"user_id","event_key"}))
public class NotificationReceipt {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser user;
    @Column(name="event_key",nullable=false,length=180)
    private String eventKey;
    public NotificationReceipt() {}
    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public String getEventKey() { return eventKey; }
    public void setEventKey(String eventKey) { this.eventKey = eventKey; }
}
