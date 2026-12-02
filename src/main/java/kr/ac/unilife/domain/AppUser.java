package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="app_user")
public class AppUser {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true, length=254)
    private String email;
    @Column(nullable=false, length=100)
    private String passwordHash;
    @Column(nullable=false, length=50)
    private String name;
    @Column(nullable=false,columnDefinition="bigint default 0")
    private long credentialVersion;
    public long getCredentialVersion() { return credentialVersion; }
    public void setCredentialVersion(long value) { credentialVersion=value; }
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="university_id")
    private University university;
    public University getUniversity() { return university; }
    public void setUniversity(University university) { this.university=university; }
    public AppUser() {}
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
