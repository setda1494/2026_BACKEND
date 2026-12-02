package kr.ac.unilife.service;
import java.util.*;
import jakarta.validation.constraints.*;
import kr.ac.unilife.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service @Transactional(readOnly=true)
public class PreferencesService {
 public static final Map<String,String> WIDGETS=new LinkedHashMap<>();
 static {WIDGETS.put("courses","오늘 수업");WIDGETS.put("urgent","마감 확인");WIDGETS.put("assignments","과제");WIDGETS.put("todos","개인 할 일");WIDGETS.put("exams","시험");WIDGETS.put("school","학사일정");WIDGETS.put("events","개인 일정");WIDGETS.put("teams","팀 프로젝트");WIDGETS.put("weather","날씨");WIDGETS.put("study","학습계획");}
 public record Form(@Min(1) @Max(14) int leadDays,List<String> widgets,Boolean deadlineNotices,Boolean teamNotices,Boolean studyNotices,Boolean academicNotices){public Form{deadlineNotices=Boolean.TRUE.equals(deadlineNotices);teamNotices=Boolean.TRUE.equals(teamNotices);studyNotices=Boolean.TRUE.equals(studyNotices);academicNotices=Boolean.TRUE.equals(academicNotices);}}
 private final AccountService accounts;private final PreferencesRepository repo;private final UserRepository users;
 public PreferencesService(AccountService a,PreferencesRepository r,UserRepository u){accounts=a;repo=r;users=u;}
 public UserPreferences get(String email){return repo.findById(accounts.current(email).getId()).orElseGet(UserPreferences::new);}
 public Map<String,Object> view(String email){var v=get(email);Set<String> selected=new HashSet<>(Arrays.asList(v.getWidgets().split(",")));Map<String,Object> m=Views.map("widgets",WIDGETS.entrySet().stream().map(e->Views.map("value",e.getKey(),"label",e.getValue(),"selected",selected.contains(e.getKey()))).toList(),"leadOptions",java.util.stream.IntStream.rangeClosed(1,14).mapToObj(i->Views.map("value",i,"selected",i==v.getLeadDays())).toList(),"deadlineNotices",v.isDeadlineNotices(),"teamNotices",v.isTeamNotices(),"studyNotices",v.isStudyNotices(),"academicNotices",v.isAcademicNotices());for(String key:WIDGETS.keySet())m.put("show_"+key,selected.contains(key));return m;}
 @Transactional public void save(String email,Form f){List<String> keys=f.widgets()==null?List.of():f.widgets();if(keys.size()>WIDGETS.size()||!WIDGETS.keySet().containsAll(keys)||f.leadDays()<1||f.leadDays()>14)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"설정 값을 확인해 주세요.");Long id=accounts.current(email).getId();users.lockById(id).orElseThrow();var v=repo.findById(id).orElseGet(UserPreferences::new);v.setId(id);v.setLeadDays(f.leadDays());v.setWidgets(String.join(",",new LinkedHashSet<>(keys)));v.setDeadlineNotices(f.deadlineNotices());v.setTeamNotices(f.teamNotices());v.setStudyNotices(f.studyNotices());v.setAcademicNotices(f.academicNotices());repo.save(v);}
}
