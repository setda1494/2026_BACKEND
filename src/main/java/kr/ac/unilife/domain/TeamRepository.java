package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TeamRepository extends JpaRepository<Team, Long> {
    java.util.Optional<Team> findByInviteCode(String inviteCode);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select t from Team t where t.id = :id")
    java.util.Optional<Team> lockById(@org.springframework.data.repository.query.Param("id") Long id);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select t from Team t where t.inviteCode = :code")
    java.util.Optional<Team> lockByInviteCode(@org.springframework.data.repository.query.Param("code") String code);
}
