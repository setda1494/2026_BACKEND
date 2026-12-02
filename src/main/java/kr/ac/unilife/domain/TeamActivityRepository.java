package kr.ac.unilife.domain;
import java.util.*;
public interface TeamActivityRepository extends org.springframework.data.jpa.repository.JpaRepository<TeamActivity,Long> {
 List<TeamActivity> findTop100ByTeamIdOrderByIdDesc(Long teamId);
 void deleteByTeamId(Long teamId);
}
