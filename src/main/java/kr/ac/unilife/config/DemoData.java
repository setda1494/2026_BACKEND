package kr.ac.unilife.config;

import java.time.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.Forms;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoData implements CommandLineRunner {
    private final AccountService accounts;
    private final PlannerService planner;
    private final TeamService teams;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String password;
    public DemoData(AccountService accounts,PlannerService planner,TeamService teams,UserRepository users,PasswordEncoder encoder,Clock clock,@Value("${app.demo-password}") String password) {
        this.accounts=accounts; this.planner=planner; this.teams=teams; this.users=users; this.encoder=encoder; this.clock=clock; this.password=password;
    }
    @Override @Transactional public void run(String... args) {
        if(password.length()<10||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("DEMO_PASSWORD는 10자 이상, UTF-8 72바이트 이하로 지정하세요.");
        String a="demo.owner@example.com", b="demo.member@example.com";
        if(users.existsByEmail(a)) {
            // Only the explicitly selected demo profile resets its two sample passwords.
            users.findByEmail(a).ifPresent(u -> u.setPasswordHash(encoder.encode(password)));
            users.findByEmail(b).ifPresent(u -> u.setPasswordHash(encoder.encode(password)));
            return;
        }
        accounts.register(new Forms.Register(a,password,"김하늘")); accounts.register(new Forms.Register(b,password,"이바다"));
        LocalDateTime now=LocalDateTime.now(clock).withSecond(0).withNano(0); LocalDate today=now.toLocalDate(); int day=today.getDayOfWeek().getValue();
        planner.saveCourse(a,null,new Forms.CourseForm("웹 프로그래밍",day,LocalTime.of(9,0),LocalTime.of(10,30),"공학관 302"));
        planner.saveCourse(a,null,new Forms.CourseForm("데이터베이스",day,LocalTime.of(13,0),LocalTime.of(14,30),"정보관 201"));
        planner.saveCourse(a,null,new Forms.CourseForm("소프트웨어 설계",day%7+1,LocalTime.of(11,0),LocalTime.of(12,30),"공학관 401"));
        planner.saveCourse(a,null,new Forms.CourseForm("자료구조",(day+1)%7+1,LocalTime.of(10,0),LocalTime.of(11,30),"정보관 103"));
        Long course=((Number)planner.courses(a).getFirst().get("id")).longValue();
        planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"ERD와 테이블 설계 제출",now.plusDays(1),Priority.HIGH,Progress.IN_PROGRESS,course,"팀원과 외래 키, 인덱스 검토하기"));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"MVC 실습 보고서",now.plusDays(5),Priority.NORMAL,Progress.PLANNED,null,"실행 화면과 테스트 결과 첨부"));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.TODO,"팀 회의 안건 정리",now.plusHours(5),Priority.NORMAL,Progress.PLANNED,null,"6주 일정과 담당 기능 확정"));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.TODO,"도서관 책 반납",now.minusDays(1),Priority.HIGH,Progress.PLANNED,null,"반납 일정을 확인하세요."));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.EXAM,"자료구조 중간고사",now.plusDays(7),Priority.HIGH,Progress.PLANNED,null,"트리, 그래프, 정렬 복습"));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.EVENT,"다음 학기 수강 신청",now.plusDays(14),Priority.NORMAL,Progress.PLANNED,null,"관심 과목 목록 준비"));
        planner.saveItem(a,null,new Forms.ItemForm(Kind.ASSIGNMENT,"개발 환경 실습",now.minusDays(2),Priority.LOW,Progress.DONE,null,"실행 확인 완료"));
        Long t=teams.create(a,new Forms.TeamForm("대학생활 플랫폼 개발팀",today.plusWeeks(6),"시간표부터 팀플까지, 우리 손으로 만드는 캠퍼스 플래너"));
        String code=(String)teams.detail(a,t).get("inviteCode"); teams.join(b,code);
        Long aid=accounts.current(a).getId(), bid=accounts.current(b).getId();
        teams.saveTask(a,t,null,new Forms.TaskForm("로그인과 회원가입 구현",today.plusDays(3),Priority.HIGH,Progress.IN_PROGRESS,aid));
        teams.saveTask(a,t,null,new Forms.TaskForm("대시보드 화면 구성",today.plusDays(5),Priority.NORMAL,Progress.PLANNED,bid));
        teams.saveTask(a,t,null,new Forms.TaskForm("요구사항과 역할 분담",today.minusDays(1),Priority.NORMAL,Progress.DONE,aid));
    }
}
