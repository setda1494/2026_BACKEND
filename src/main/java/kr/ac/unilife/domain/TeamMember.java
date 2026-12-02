package kr.ac.unilife.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name="team_member", uniqueConstraints=@UniqueConstraint(name="uk_team_member", columnNames={"team_id","user_id"}), indexes=@Index(name="ix_member_user",columnList="user_id"))
public class TeamMember {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private Team team;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(nullable=false)
    private AppUser user;
    public TeamMember() {}
    public Long getId() { return id; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
}
