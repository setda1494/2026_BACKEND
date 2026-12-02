package kr.ac.unilife.calendar;
import java.util.*;
import kr.ac.unilife.service.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional(readOnly=true)
public class AcademicChangeService {
 private final AccountService accounts;private final AcademicChangeRepository changes;
 public AcademicChangeService(AccountService a,AcademicChangeRepository c){accounts=a;changes=c;}
 public List<Map<String,Object>> list(String email){var u=accounts.current(email).getUniversity();if(u==null)return List.of();return changes.findTop100ByUniversityIdOrderByIdDesc(u.getId()).stream().map(c->Views.map("id",c.id,"title",c.title,"kind",c.kind,"label",c.kind.equals("ADDED")?"새 일정":"변경","before",c.beforeText,"after",c.afterText,"sourceUrl",c.sourceUrl,"changedAt",java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'KST'").withZone(java.time.ZoneId.of("Asia/Seoul")).format(c.changedAt))).toList();}
}
