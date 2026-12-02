package kr.ac.unilife.domain;
import jakarta.persistence.*;
@Entity
@Table(name="account_recovery")
public class AccountRecovery {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(nullable=false,unique=true)
    private AppUser user;
    @Column(unique=true,length=64)
    private String recoveryCodeHash;
    @Column(unique=true,length=64)
    private String resetTokenHash;
    @Column
    private java.time.Instant resetExpiresAt;
    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser value) { user=value; }
    public String getRecoveryCodeHash() { return recoveryCodeHash; }
    public void setRecoveryCodeHash(String value) { recoveryCodeHash=value; }
    public String getResetTokenHash() { return resetTokenHash; }
    public void setResetTokenHash(String value) { resetTokenHash=value; }
    public java.time.Instant getResetExpiresAt() { return resetExpiresAt; }
    public void setResetExpiresAt(java.time.Instant value) { resetExpiresAt=value; }
}
