package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MemberRepository extends JpaRepository<TeamMember, Long> {
    boolean existsByTeamIdAndUserId(Long teamId, Long userId);
    java.util.List<TeamMember> findByTeamIdOrderByIdAsc(Long teamId);
    java.util.List<TeamMember> findByUserIdOrderByIdDesc(Long userId);
    java.util.Optional<TeamMember> findByTeamIdAndUserId(Long teamId, Long userId);
    void deleteByTeamId(Long teamId);
}
