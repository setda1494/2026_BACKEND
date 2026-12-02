package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ChatRepository extends JpaRepository<ChatMessage,Long> {
    java.util.List<ChatMessage> findTop50ByTeamIdOrderByIdDesc(Long teamId);
    java.util.List<ChatMessage> findTop50ByTeamIdAndIdGreaterThanOrderByIdAsc(Long teamId,Long after);
    java.util.List<ChatMessage> findTop50ByTeamIdAndIdLessThanOrderByIdDesc(Long teamId,Long before);
    void deleteByTeamId(Long teamId);
}
