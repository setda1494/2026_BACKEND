> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# 교수님 기술 질의응답 50문항

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 사용 방법

정답을 외우기보다 답변에 나온 파일을 열고 검사 조건을 가리키며 설명한다. 각 답변은 현재 구현과 일반 개념을 연결한 예시다. 작성자의 확인되지 않은 선택 동기나 운영 전체 검증 결과를 추가하지 않는다.

## 기초 질문 20개

### B01 이 프로젝트는 어떤 문제를 해결하나요?

**답변 예시:** 수업·과제·시험·개인 일정·팀 작업을 하나의 웹 서비스에서 확인하는 프로젝트입니다. DashboardController는 개인·팀·학습·학교·날씨 정보를 모아 화면을 만듭니다. 이용률 향상 같은 성과 수치는 측정하지 않았습니다.

**실제 근거:** [DashboardController.java 21행](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L21)

### B02 사용한 언어와 프레임워크는 무엇인가요?

**답변 예시:** Java 21과 Spring Boot 3.5.16입니다. MVC, Mustache, JPA, Security, Validation, Mail starter를 사용합니다. Gradle은 빌드 도구이며 배포 라이브러리 버전은 아키텍처 문서의 실제 JAR 목록으로 확인할 수 있습니다.

**실제 근거:** [build.gradle 3행](../../build.gradle#L3)

### B03 MVC에서 각 요소는 무엇인가요?

**답변 예시:** Controller는 요청을 받아 Service를 호출하고 Model에 화면 데이터를 넣습니다. View는 Mustache 템플릿입니다. Model은 화면 값과 도메인 데이터의 표현을 가리키며, MVC의 Model을 DB Entity 하나와 완전히 같은 개념으로 보면 안 됩니다.

**실제 근거:** [PlannerController.java 16행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L16)

### B04 Controller와 Service를 왜 구분하나요?

**답변 예시:** 현재 Controller는 Principal·요청 매개변수·폼 검증·응답 화면을 연결하고 Service는 소유권과 업무 규칙 및 저장을 처리합니다. HTTP 처리와 업무 처리를 분리하는 효과를 코드에서 확인할 수 있습니다. 이것을 작성자의 인터뷰로 확인한 선택 동기라고 주장하지는 않습니다.

**실제 근거:** [PlannerService.java 45행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L45)

### B05 Repository는 무슨 역할인가요?

**답변 예시:** DB 접근 인터페이스입니다. ItemRepository는 JpaRepository를 상속하고 findByIdAndOwnerId 같은 파생 메서드를 선언합니다. 구현 클래스는 Spring Data가 제공하며 서비스는 해당 인터페이스에 의존합니다.

**실제 근거:** [ItemRepository.java 3행](../../src/main/java/kr/ac/unilife/domain/ItemRepository.java#L3)

### B06 Entity와 DTO는 무엇이 다른가요?

**답변 예시:** Entity는 JPA가 영속성을 관리하는 클래스이고 DTO는 요청·응답 전달 형태입니다. WorkItem은 테이블과 연결되고 Forms.ItemForm은 HTTP 입력과 검증 조건을 담습니다. 이 프로젝트의 응답은 record뿐 아니라 View Map도 사용합니다.

**실제 근거:** [Forms.java 24행](../../src/main/java/kr/ac/unilife/web/Forms.java#L24)

### B07 DI와 생성자 주입을 코드에서 설명해 보세요.

**답변 예시:** 생성자가 필요한 의존 객체를 받는 방식입니다. PlannerService는 AccountService와 Repository, Clock 등을 생성자로 받습니다. 서비스가 매번 DB 저장소나 시계를 새로 만들지 않아 테스트에서 의존성을 분리하기 쉽습니다.

**실제 근거:** [PlannerService.java 20행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L20)

### B08 브라우저와 서버는 어떻게 통신하나요?

**답변 예시:** 대부분은 같은 Spring Boot 서버로 HTML 폼을 전송하고 Mustache HTML을 받습니다. 캘린더·대학 검색·알림 배지는 fetch로 JSON을 받으며 팀 채팅은 POST JSON과 SSE를 결합합니다. 별도 React 서버와 REST 전용 백엔드로 구성된 것은 아닙니다.

**실제 근거:** [calendar.js 54행](../../src/main/resources/static/js/calendar.js#L54)

### B09 GET과 POST는 어떻게 쓰나요?

**답변 예시:** GET은 목록·폼·피드 조회에 사용하고 POST는 등록·수정·삭제·로그인·읽음 처리에 사용합니다. 이 코드에는 일정 수정용 PUT이나 DELETE 매핑이 없습니다. HTTP 일반론과 현재 구현의 폼 기반 경로를 구분해 설명합니다.

**실제 근거:** [PlannerController.java 64행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L64)

### B10 폼 저장 후 왜 302로 이동하나요?

**답변 예시:** Controller가 redirect: 문자열을 반환해 저장 후 목록이나 상세 화면으로 이동합니다. POST 결과에서 GET 화면으로 전환하는 PRG 형태입니다. 새로고침이 같은 POST를 반복하는 상황을 줄일 수 있지만 모든 중복 저장 경쟁을 해결하는 것은 아닙니다.

**실제 근거:** [PlannerController.java 62행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L62)

### B11 PK와 FK는 무엇이고 예시는 무엇인가요?

**답변 예시:** PK는 행 식별과 유일성을, FK는 참조하는 행의 존재를 DB가 검사하는 제약입니다. COURSE.ID는 PK이고 OWNER_ID는 APP_USER.ID를 참조합니다. 단순 Long 식별자 컬럼이 모두 FK인 것은 아니며 USER_PREFERENCES.ID는 물리 FK가 없습니다.

**실제 근거:** [Course.java 11행](../../src/main/java/kr/ac/unilife/domain/Course.java#L11)

### B12 사용자와 팀의 다대다 관계는 어떻게 표현하나요?

**답변 예시:** TEAM_MEMBER가 사용자와 팀의 관계를 행으로 저장합니다. 두 ManyToOne 관계와 (team_id,user_id) UNIQUE가 있으며 동일 사용자의 동일 팀 중복 가입을 막습니다. @ManyToMany로 자동 생성한 이름 없는 조인 테이블로 설명하면 안 됩니다.

**실제 근거:** [TeamMember.java 7행](../../src/main/java/kr/ac/unilife/domain/TeamMember.java#L7)

### B13 현재 DBMS는 무엇인가요?

**답변 예시:** 실행 JAR와 운영 파일의 별도 읽기 전용 복사본에서 H2 2.3.232를 확인했습니다. JDBC 파일 URL과 JPA/Hibernate를 사용합니다. MySQL·PostgreSQL 운영 서버로 배포한 프로젝트라고 답하면 실제 구성과 다릅니다.

**실제 근거:** [application.properties 4행](../../src/main/resources/application.properties#L4)

### B14 ORM은 무엇이고 사용 범위는 어디인가요?

**답변 예시:** 객체와 관계형 테이블의 매핑을 다루는 방식입니다. 이 프로젝트는 JPA Entity와 Spring Data Repository를 사용하고 Hibernate가 이를 실행합니다. 운영 상태에서 고정 select 1을 실행하는 JdbcTemplate도 있어 모든 DB 접근이 오직 ORM인 것은 아닙니다.

**실제 근거:** [OperationsService.java 17행](../../src/main/java/kr/ac/unilife/service/OperationsService.java#L17)

### B15 인증과 인가는 무엇이 다른가요?

**답변 예시:** 인증은 로그인한 사용자가 누구인지 확인하는 절차이고, 인가는 그 사용자가 해당 데이터에 접근할 수 있는지 확인하는 절차입니다. SecurityConfig의 로그인과 TeamService의 memberTeam·owner 검사는 서로 다른 책임입니다.

**실제 근거:** [TeamService.java 24행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L24)

### B16 세션은 어디에 사용하나요?

**답변 예시:** Spring Security 인증 상태와 UNILIFE_CREDENTIAL_VERSION을 서버 세션에 둡니다. 브라우저는 세션 쿠키로 요청을 연결합니다. JWT를 발급해 localStorage에 저장하는 코드는 없으며 테마 localStorage와 인증을 혼동하면 안 됩니다.

**실제 근거:** [SecurityConfig.java 27행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L27)

### B17 비밀번호는 암호화해서 복원하나요?

**답변 예시:** 원문 복원용 양방향 암호화가 아니라 BCrypt 해시를 저장합니다. 등록 시 encode하고 인증 시 프레임워크의 PasswordEncoder 비교 흐름을 사용합니다. 비밀번호와 고엔트로피 복구 코드의 SHA-256 저장 방식을 구분합니다.

**실제 근거:** [SecurityConfig.java 17행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L17)

### B18 입력 검증은 어디서 하나요?

**답변 예시:** Forms의 @NotBlank·@Email·@Size·@NotNull과 Controller의 @Valid가 형식을 검사합니다. 서비스에서는 시간 순서·소유권·팀 멤버십 같은 업무 조건을 추가 검사합니다. 브라우저 required만으로 서버 검증을 대신하지 않습니다.

**실제 근거:** [Forms.java 20행](../../src/main/java/kr/ac/unilife/web/Forms.java#L20)

### B19 트랜잭션은 왜 필요한가요?

**답변 예시:** 여러 DB 변경을 한 작업 단위로 다루기 위해 사용합니다. 팀 삭제는 활동·채팅·작업·멤버·팀을 순서대로 지우고 Service의 @Transactional 범위에서 처리합니다. 외부 메일이나 HTTP까지 같은 원자적 DB 작업이 되는 것은 아닙니다.

**실제 근거:** [TeamService.java 75행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L75)

### B20 예외가 나면 어떤 응답을 주나요?

**답변 예시:** ErrorAdvice가 업무 HTTP 예외와 바인딩·자료형·중복 저장 오류를 받아 오류 화면과 상태를 설정합니다. JSON 요청이라고 해서 오류도 반드시 JSON이라는 계약은 없습니다. 로그인 실패는 보안 필터의 실패 URL 흐름도 함께 봐야 합니다.

**실제 근거:** [ErrorAdvice.java 13행](../../src/main/java/kr/ac/unilife/web/ErrorAdvice.java#L13)

## 코드 구현 질문 20개

### C01 로그인 POST를 처리하는 Controller는 어디 있나요?

**답변 예시:** 별도 POST /login Controller는 없습니다. SecurityConfig.formLogin이 필터를 구성하고 AuthController는 GET 로그인 화면만 제공합니다. 성공 핸들러가 자격 버전을 세션에 기록합니다.

**실제 근거:** [SecurityConfig.java 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26)

### C02 이메일은 어떻게 정규화하나요?

**답변 예시:** Register record의 compact constructor에서 trim·소문자화를 하고 로그인 조회도 trim·소문자화를 합니다. 계정 중복 검사는 existsByEmail, 최종 제약은 APP_USER.EMAIL UNIQUE입니다. 입력 정규화와 DB 유일성을 함께 설명해야 합니다.

**실제 근거:** [Forms.java 14행](../../src/main/java/kr/ac/unilife/web/Forms.java#L14)

### C03 다른 사용자의 일정 ID를 넣으면 어떻게 되나요?

**답변 예시:** PlannerService.ownedItem이 findByIdAndOwnerId로 현재 계정 ID를 함께 검사합니다. 맞는 행이 없으면 404 업무 예외입니다. 프론트에서 버튼을 숨기는 것만으로 권한을 보장하는 구조가 아닙니다.

**실제 근거:** [PlannerService.java 24행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L24)

### C04 수업 시간 중복은 어떤 조건인가요?

**답변 예시:** 같은 사용자·같은 요일의 기존 수업에 대해 새 시작이 기존 종료보다 앞서고 새 종료가 기존 시작보다 뒤인지 확인합니다. 수정 대상 ID는 제외하며 종료가 시작보다 늦어야 합니다. 겹침 규칙은 DB CHECK가 아니라 서비스 검사입니다.

**실제 근거:** [PlannerService.java 30행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L30)

### C05 수업 삭제 시 연결된 과제도 삭제하나요?

**답변 예시:** 아닙니다. 연결 WorkItem의 course를 null로 바꾼 뒤 Course를 삭제합니다. FK가 RESTRICT이므로 참조를 정리하고 개인 일정 자체는 보존합니다.

**실제 근거:** [PlannerService.java 38행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L38)

### C06 개인 일정 삭제 시 학습계획은 어떻게 하나요?

**답변 예시:** 해당 itemId를 참조하는 StudySession의 item을 null로 해제하고 개인 일정만 삭제합니다. 이 과정은 사용자 잠금과 트랜잭션 안에서 수행합니다. 학습 세션까지 자동 연쇄 삭제한다고 설명하면 다릅니다.

**실제 근거:** [PlannerService.java 50행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L50)

### C07 팀원 탈퇴와 작업 배정이 경합하면요?

**답변 예시:** 관련 쓰기는 writableTeam에서 같은 TEAM 행을 PESSIMISTIC_WRITE로 잠그고 팀 소속을 확인합니다. 탈퇴 시 기존 배정을 null로 해제하며 배정 시 현재 TEAM_MEMBER 존재를 확인합니다. 모든 서비스의 동시 수정 충돌을 해결한 것으로 확대하지 않습니다.

**실제 근거:** [TeamRepository.java 5행](../../src/main/java/kr/ac/unilife/domain/TeamRepository.java#L5)

### C08 같은 팀에 여러 번 참가하면요?

**답변 예시:** 팀 행을 초대 코드로 잠근 뒤 멤버십이 없을 때만 새 행을 만듭니다. DB에도 복합 UNIQUE가 있습니다. 코드의 사전 확인과 DB 제약은 서로 보완하는 역할입니다.

**실제 근거:** [TeamService.java 61행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L61)

### C09 담당자가 팀원이 아닌 사용자여도 배정되나요?

**답변 예시:** TeamService.saveTask에서 MemberRepository.findByTeamIdAndUserId로 현재 팀원을 조회합니다. 실패하면 400입니다. TEAM_TASK의 ASSIGNEE_ID FK는 사용자 존재만 보장하므로 팀 소속 조건은 서비스에서 추가 보장합니다.

**실제 근거:** [TeamService.java 79행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L79)

### C10 댓글은 어느 테이블에 저장하나요?

**답변 예시:** TEAM_ACTIVITY에 kind와 body를 저장합니다. TASK_ID·TASK_TITLE·ACTOR는 활동 당시 정보를 남기며 TASK_ID의 물리 FK는 없습니다. 별도 댓글 Entity가 있다고 답하면 안 됩니다.

**실제 근거:** [TeamService.java 87행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L87)

### C11 채팅이 WebSocket인가요?

**답변 예시:** 아닙니다. 클라이언트 전송은 HTTP POST JSON이고 수신은 EventSource/SSE입니다. 서버는 1초마다 DB를 조회하여 messages 이벤트를 보냅니다. SSE 연결에서 HTTP 세션과 팀 권한을 계속 확인합니다.

**실제 근거:** [ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44)

### C12 채팅 메시지가 두 번 보이지 않게 어떻게 하나요?

**답변 예시:** 브라우저의 seen Set이 ID로 중복 렌더링을 막습니다. 저장 POST의 응답과 SSE에서 같은 메시지를 받을 수 있기 때문입니다. 이 Set은 화면 중복 방지이며 서버에 메시지를 정확히 한 번 저장한다는 분산 보장은 아닙니다.

**실제 근거:** [chat.js 16행](../../src/main/resources/static/js/chat.js#L16)

### C13 알림 읽음은 어떻게 중복을 방지하나요?

**답변 예시:** 사용자 행을 잠근 후 현재 사용자에게 유효한 알림 key인지 검사하고, 존재 여부를 확인해 receipt를 저장합니다. DB는 (user_id,event_key) UNIQUE입니다. 단독 event_key를 전 사용자에 걸친 UNIQUE로 해석하면 안 됩니다.

**실제 근거:** [NotificationService.java 44행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L44)

### C14 자동 학습 분할은 AI인가요?

**답변 예시:** 아닙니다. 7일 내 09~21시 후보를 15분씩 이동하며 수업·기존 학습과 겹치지 않는 슬롯을 찾는 규칙 기반 코드입니다. 필요한 횟수를 다 채우지 못하면 예외로 롤백합니다. 로컬 AI 추천 기능과 별개입니다.

**실제 근거:** [StudyPlanService.java 30행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L30)

### C15 캘린더의 종료일이 하루 늦어지는 이유는요?

**답변 예시:** 저장된 종일 일정 종료일은 포함 범위이고 FullCalendar 피드의 end는 제외 범위입니다. feed에서 날짜를 하루 더합니다. 시간 일정에는 +09:00 offset을 붙이며 모든 이벤트에 무조건 하루를 더하지 않습니다.

**실제 근거:** [IntegratedCalendarService.java 87행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L87)

### C16 검색을 빨리 입력하면 응답 순서가 바뀌지 않나요?

**답변 예시:** 학교 선택 JS는 250ms debounce·AbortController·sequence 비교를 사용합니다. 이전 요청을 취소하고 늦게 끝난 응답도 현재 순서와 다르면 버립니다. 서버는 검색을 읽기 전용으로 처리합니다.

**실제 근거:** [university-selector.js 24행](../../src/main/resources/static/js/university-selector.js#L24)

### C17 학사 수집 실패 시 기존 일정을 지우나요?

**답변 예시:** CalendarSyncService는 유효한 수집 결과를 확인한 뒤 트랜잭션에서 반영합니다. 예외 시 수집원·실행 상태를 실패로 기록하고 기존 정상 일정은 유지합니다. 원문에서 누락된 일정 자동 삭제나 완전 동기화를 보장한다고 말하지 않습니다.

**실제 근거:** [CalendarSyncService.java 51행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L51)

### C18 비밀번호 재설정 후 기존 로그인은 어떻게 되나요?

**답변 예시:** 비밀번호 해시를 바꾸고 credentialVersion을 증가시킵니다. 후속 HTTP 요청은 CredentialVersionFilter, 채팅 연결은 validSession 검사에서 세션 버전을 대조합니다. 전 세계 모든 열린 브라우저를 즉시 실시간 강제 종료한다고 표현하지 않습니다.

**실제 근거:** [RecoveryService.java 59행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L59)

### C19 다크 모드 설정도 DB에 저장하나요?

**답변 예시:** theme.js가 localStorage의 unilife-theme을 사용합니다. USER_PREFERENCES는 위젯·알림 설정용입니다. 브라우저 탭 간 storage 이벤트도 처리하지만 다른 기기에 DB로 동기화하는 기능은 아닙니다.

**실제 근거:** [theme.js 5행](../../src/main/resources/static/js/theme.js#L5)

### C20 AI가 반환한 결과를 그대로 저장하나요?

**답변 예시:** 저장하지 않습니다. 허용된 일정 ID인지, 중복이 없는지, 분량 5~180분과 문자열 형태인지 검사하여 화면 값으로 변환합니다. 추천 요청에 일정 수정 Repository 호출은 없습니다.

**실제 근거:** [OllamaClient.java 51행](../../src/main/java/kr/ac/unilife/service/OllamaClient.java#L51)

## 심화 기술 질문 10개

### A01 JPA 변경 감지와 save의 차이를 설명해 보세요.

**답변 예시:** 트랜잭션 안에서 조회한 관리 상태 Entity의 필드를 바꾸면 flush 시 변경이 반영됩니다. updateProfile은 별도 save 없이 setter를 사용하고 saveItem은 save를 호출합니다. flush는 DB 동기화 시점이며 커밋과 같은 의미가 아니므로 saveAndFlush 직후에도 트랜잭션이 실패하면 롤백할 수 있습니다.

**실제 근거:** [AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42)

### A02 LAZY와 open-in-view=false인데 화면에서 관계를 어떻게 읽나요?

**답변 예시:** 트랜잭션이 있는 서비스에서 관계를 읽고 View Map을 만드는 경로가 많습니다. UserRepository.findByEmail에는 university EntityGraph도 있습니다. 모든 N+1을 해결했다고 볼 수는 없고 목록 매핑과 Controller의 직접 Repository 조회는 별도로 확인해야 합니다.

**실제 근거:** [UserRepository.java 4행](../../src/main/java/kr/ac/unilife/domain/UserRepository.java#L4)

### A03 USER_PREFERENCES.ID가 사용자 ID인데 왜 FK가 아니죠?

**답변 예시:** 동일한 값이라는 애플리케이션 규칙과 DB FK 제약은 다릅니다. Entity는 Long id를 직접 선언하며 APP_USER 관계 annotation이 없고 실제 메타데이터에도 FK가 없습니다. 고아 설정 가능성은 DB 차원에서 막지 못하므로 명시적 FK 및 삭제 정책이 개선안입니다.

**실제 근거:** [UserPreferences.java 5행](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L5)

### A04 정규화가 완벽한가요?

**답변 예시:** 아닙니다. WIDGETS CSV와 연간 EVENTS_JSON은 반복 집합을 문자열에 넣은 예외입니다. 활동·학사 변경 이력에는 당시 내용을 복사하고 ACADEMIC_EVENT는 SOURCE_ID와 UNIVERSITY_ID의 중복 종속을 가집니다. 단순히 모든 PK가 ID라는 이유로 3NF 완료라고 주장하지 않습니다.

**실제 근거:** [UserPreferences.java 7행](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L7)

### A05 동시에 같은 일정을 수정하면 덮어쓰기를 막나요?

**답변 예시:** 팀 쓰기 등 특정 경로에는 비관적 잠금이 있지만 모든 Entity에 @Version이 있는 것은 아닙니다. 따라서 일반 개인 일정 편집은 마지막 저장으로 덮어써질 여지가 있습니다. 낙관적 잠금·버전 충돌 응답은 향후 개선으로 구분합니다.

**실제 근거:** [WorkItem.java 8행](../../src/main/java/kr/ac/unilife/domain/WorkItem.java#L8)

### A06 배치 외부 요청과 DB 트랜잭션을 왜 분리했나요?

**답변 예시:** CalendarSyncService는 짧은 claim 트랜잭션 뒤에 외부 수집을 하고 다시 트랜잭션으로 반영합니다. 네트워크 대기 동안 DB 잠금을 오래 잡지 않는 효과를 코드에서 확인할 수 있습니다. 그 사이 설정이 달라질 수 있으므로 반영 단계에서 enabled를 다시 검사합니다.

**실제 근거:** [CalendarSyncService.java 72행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L72)

### A07 서버를 여러 대로 늘리면 지금 구조에서 무엇이 어려운가요?

**답변 예시:** 파일 H2·메모리 세션·ChatStreams 연결 맵·복구 요청 제한 맵·AI Semaphore·날씨 캐시는 프로세스별 상태입니다. 외부 DB와 세션·분산 제한·이벤트 전달 정책이 필요할 수 있습니다. 실제 Redis나 메시지 브로커가 이미 설치되어 연동됐다고 설명하지 않습니다.

**실제 근거:** [ChatStreams.java 17행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L17)

### A08 CSRF와 XSS를 어떤 코드로 구분하나요?

**답변 예시:** CSRF는 의도하지 않은 인증된 변경 요청을 막는 문제이고 hidden 토큰 또는 X-CSRF-TOKEN으로 처리합니다. XSS는 출력이 실행 코드로 해석되는 문제이며 Mustache 기본 이스케이프와 JS textContent를 사용합니다. 두 대책은 서로 대체되지 않으며 임의 innerHTML 사용이 안전해지는 것도 아닙니다.

**실제 근거:** [chat.js 25행](../../src/main/resources/static/js/chat.js#L25)

### A09 복구 코드에는 왜 BCrypt 대신 SHA-256을 사용하나요?

**답변 예시:** 코드는 SecureRandom 32바이트를 Base64 URL 형식으로 만든 높은 무작위성을 가진 값이고 비교 조회용 해시를 저장합니다. 사람이 고른 비밀번호와 입력 분포가 다릅니다. 코드에서 그런 생성과 저장을 확인할 수 있지만 무작위성 분석이나 보안 감사 완료를 주장하는 답변은 아닙니다.

**실제 근거:** [RecoveryService.java 86행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L86)

### A10 실행 JAR를 복사해 실행하는 이유와 이번 증거의 한계는요?

**답변 예시:** run-configured.py는 빌드 JAR의 SHA-256 이름으로 불변 사본을 만들고 execve합니다. 이후 빌드가 실행 중인 JAR를 덮어쓰는 위험을 줄이는 코드입니다. 이번에는 실행 PID·JAR 해시·내장 소스 일치를 확인했으며 운영 DB는 실행 중 파일 복사본이어서 트랜잭션 일관 스냅샷까지 보장하지 않습니다.

**실제 근거:** [run-configured.py 80행](../../scripts/run-configured.py#L80)


## 인증 방식 추가 질문 10개 (기존 50개와 합계 60개)

PPT 23~25장과 연결한다. 코드 근거는 현재 Campus의 구현이며 JWT 비교 일반 원리는 위의 Spring Security 및 OWASP 공식 자료를 참고한다.

### A01 왜 JWT 대신 세션인가요?

**답변 예시:** 현재처럼 화면과 API를 같은 서버에서 제공하는 구조에서는 Security 폼 로그인과 서버 세션을 활용하여 별도 토큰 발급·갱신 로직을 줄일 수 있습니다. 당시 선택 기록은 미확인이므로 현재 구조에 적합한 이유로 설명합니다.

**현재 구현 근거:** [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java)

### A02 세션의 단점은 무엇인가요?

**답변 예시:** 서버가 상태를 보관하므로 메모리와 만료 관리가 필요합니다. 여러 서버에서는 세션 공유 또는 고정 라우팅과 장애 정책이 필요합니다. 현재 공유 세션이나 재시작 후 인증 복구를 보장하는 구현은 확인하지 않았습니다.

**현재 구현 근거:** [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java)

### A03 JWT의 장점과 단점은 무엇인가요?

**답변 예시:** 여러 검증 서버가 서명을 확인하도록 설계할 수 있습니다. 대신 발급·만료·갱신·키 관리와 만료 전 폐기 정책을 설계해야 합니다. 이번 로컬 구현은 15분 액세스 토큰과 메모리 폐기를 추가했으며 갱신 토큰은 없습니다.

**현재 구현 근거:** [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java)

### A04 JWT가 세션보다 안전한가요?

**답변 예시:** 방식만으로 결정되지 않습니다. 탈취 대응, HTTPS, 검증 정책과 보관 방식에 달려 있습니다. 서명 JWT의 payload는 일반적으로 암호화된 비밀 정보가 아닙니다. Campus는 HttpOnly·SameSite 쿠키 설정과 public 프로필의 Secure 설정을 사용합니다.

**현재 구현 근거:** [application.properties L10](../../src/main/resources/application.properties) / [application-public.properties L4](../../src/main/resources/application-public.properties)

### A05 쿠키와 JWT의 차이는 무엇인가요?

**답변 예시:** 쿠키는 브라우저의 저장·전송 수단이고 JWT는 클레임을 담는 토큰 형식입니다. 세션 식별자나 JWT 모두 쿠키로 운반할 수 있습니다. Campus의 인증 쿠키는 JSESSIONID 세션 식별자입니다.

**현재 구현 근거:** [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java)

### A06 로그인하면 30분 뒤에 무조건 종료되나요?

**답변 예시:** 기본 설정의 30분은 비활성 세션 만료입니다. 로그인 시각부터 무조건 30분 후 종료된다는 의미는 아닙니다. 실제 운영에서 시간 경과 만료 테스트는 새로 실행하지 않았습니다.

**현재 구현 근거:** [application.properties L12](../../src/main/resources/application.properties)

### A07 로그아웃과 비밀번호 변경은 어떻게 반영되나요?

**답변 예시:** 기본 로그아웃 처리로 현재 세션을 무효화합니다. 비밀번호 변경 뒤에는 후속 요청의 CredentialVersionFilter가 DB 자격 버전과 세션 값을 대조해 불일치 시 무효화합니다. 모든 기기에 실시간 푸시 종료된다고 설명하지 않습니다.

**현재 구현 근거:** [SecurityConfig.java L31](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java) / [CredentialVersionFilter.java L18](../../src/main/java/kr/ac/unilife/config/CredentialVersionFilter.java) / [AccountService.java L36](../../src/main/java/kr/ac/unilife/service/AccountService.java)

### A08 JWT로 바꾸면 CSRF가 없어지나요?

**답변 예시:** 쿠키에 JWT를 넣어 자동 전송하면 CSRF 대책이 여전히 필요합니다. Authorization 헤더로 명시 전송하는 경우와 구분해야 합니다. 현재 폼은 CSRF hidden 값을 전송합니다.

**현재 구현 근거:** [csrf.mustache L1](../../src/main/resources/templates/partials/csrf.mustache)

### A09 JWT를 쓰면 DB 조회도 없어지나요?

**답변 예시:** 서명 검증만 로컬에서 할 수 있도록 설계할 수 있지만 계정 상태·권한·토큰 폐기 정책에 따라 조회가 필요합니다. 현재 Campus는 validSession에서 사용자와 자격 버전을 확인하므로 세션을 써도 DB 조회가 발생합니다.

**현재 구현 근거:** [AccountService.java L36](../../src/main/java/kr/ac/unilife/service/AccountService.java)

### A10 언제 JWT 전환을 검토할 건가요?

**답변 예시:** 독립 모바일 앱이나 외부 API, 여러 검증 서버 등의 요구가 생기면 검토할 수 있습니다. 먼저 요구사항과 폐기·갱신·보관 정책을 설계하고 비교해야 합니다. 이번에는 API 클라이언트를 위한 JWT 로그인을 로컬에 추가했고 운영에도 배포하고 공개 HTTPS 인증을 검증했습니다.

**현재 구현 근거:** [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java)

일반 원리 참고: [Spring 세션 관리](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/session-management.html), [Spring 로그아웃](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html), [OWASP JWT](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html).


## JWT API 추가 보완 (2026-12-02, 로컬 구현·운영 적용 완료)

사용자 선택에 따라 **기존 세션 로그인 유지 + JWT API 추가**로 구현했다. 서버 렌더링 화면·폼·SSE는 기존 JSESSIONID 세션을 사용하며 UI 로그인 버튼을 JWT로 전환하지 않았다. 소셜 로그인이나 OAuth 인가 서버를 추가한 것은 아니다.

| HTTP | 경로 | 요청 | 응답 | 인증 |
|---|---|---|---|---|
| POST | /api/auth/login | application/json의 email, password | accessToken, tokenType=Bearer, expiresIn=900 | 비밀번호 검증 |
| GET | /api/auth/me | Authorization: Bearer <발급받은 토큰> | email, authentication=JWT | JWT 필수 |
| POST | /api/auth/logout | Authorization: Bearer <발급받은 토큰> | 204 | JWT 필수 |

API 전용 경로와 Authorization 헤더가 있는 /api/** 요청에는 우선순위 1의 stateless Security 체인을 적용한다. JWT 전용 경로는 기존 세션 쿠키가 있어도 인증하지 않는다. 잘못된 토큰에서 세션 인증으로 우회하지 않는다. Authorization 헤더가 없는 기존 /api/** 요청은 기존 화면 세션 정책을 유지한다. /profile, /items와 /teams 등의 화면·SSE는 Bearer JWT 대상으로 추가하지 않았다.

```mermaid
sequenceDiagram
 participant C as API 클라이언트
 participant W as TokenAuthController
 participant S as JwtLoginService
 participant A as DaoAuthenticationProvider
 participant DB as UserRepository / H2
 C->>W: POST /api/auth/login (JSON)
 W->>S: login(email,password,address)
 S->>A: 인증 요청
 A->>DB: 이메일로 사용자 조회
 A-->>S: BCrypt 검증 후 AccountPrincipal
 S-->>C: RS256 JWT (15분)
 C->>S: 별도 Security 체인을 통한 Bearer API 요청
 S->>DB: 계정 자격 버전 확인
 S-->>C: 검증 후 API 응답
```

서명은 Spring Security/Nimbus의 RS256을 사용한다. issuer=campus, audience=campus-api, 만료·not-before·issued-at, 토큰 ID, 계정 자격 버전과 폐기 여부를 확인한다. 일반 서명 JWT는 암호화가 아니므로 비밀번호나 비밀값을 payload에 넣지 않는다. 발급 응답은 no-store이다. 로그인은 원격 주소별 15분에 30회로 제한한다. 프록시 환경에서 실제 클라이언트 주소를 신뢰하는 정책은 배포 환경에서 따로 검토해야 하며 임의 X-Forwarded-For 값을 인증 근거로 쓰지 않는다.

로그아웃은 해당 JWT ID를 만료까지 메모리 폐기 목록에 보관한다. 다른 JWT나 기존 화면 세션을 일괄 로그아웃시키지 않는다. 비밀번호 변경은 DB credentialVersion을 바꾸므로 다음 JWT API 요청에서 기존 토큰을 거절한다. **JWT 검증도 계정 버전 확인 때문에 DB를 조회한다.**

키는 프로세스 시작 시 메모리에서 생성하며 파일·문서에 저장하지 않는다. 재시작하면 이전 JWT는 서명이 맞지 않아 무효가 된다. 다중 서버 키 공유나 지속 키 관리, 갱신 토큰은 현재 구현하지 않았다. 액세스 토큰 만료 후 다시 로그인한다. 폐기 목록과 로그인 제한 목록에는 크기 제한이 있다. 이 방식은 단일 프로세스 로컬 구현 범위이며 운영 배포 완료나 분산 인증 완성을 뜻하지 않는다.

브라우저용 기존 체인은 CSRF를 유지한다. Bearer API 체인은 쿠키 인증을 사용하지 않으므로 그 체인에 한해 CSRF를 비활성화한다. JWT를 쿠키로 자동 전송하도록 바꾸면 이 전제를 다시 검토해야 한다. 클라이언트의 토큰 보관 UI는 추가하지 않았다.

소스 근거:
- [TokenAuthController](../../src/main/java/kr/ac/unilife/web/TokenAuthController.java): JSON 검증, 로그인 응답, me, logout.
- [JwtLoginService](../../src/main/java/kr/ac/unilife/service/JwtLoginService.java): 인증 위임, 발급·검증·폐기·요청 제한.
- [JwtApiSecurityConfig](../../src/main/java/kr/ac/unilife/config/JwtApiSecurityConfig.java): 체인 선택, stateless, Bearer 검증. 기존 SecurityConfig는 화면 로그인을 유지한다.
- [JwtApiTest](../../src/test/java/kr/ac/unilife/JwtApiTest.java), [JwtLifetimeTest](../../src/test/java/kr/ac/unilife/JwtLifetimeTest.java): 발급·변조·로그아웃·자격 버전·만료·재시작·세션 호환 검사.

**교수님 질문: 결국 JWT를 사용하나요?** 기존 운영 화면은 세션 방식입니다. API 클라이언트를 위한 별도 JWT 로그인을 운영에도 배포했습니다. 운영에도 배포하고 공개 HTTPS 인증을 검증했습니다.

**교수님 질문: 왜 두 가지 방식을 유지하나요?** 기존 Mustache 화면과 SSE의 인증 계약을 유지하면서 API 클라이언트의 Bearer 인증을 분리하기 위해서입니다. 이는 이번 사용자 요청에 따른 변경 이유이며 최초 세션 선택 당시의 팀 의사결정 기록과는 구분합니다.

**최승주 대본:** “기존 웹 화면에는 세션을 유지하고 JWT 전용 API를 추가했습니다. 로그인 API가 JSON을 받고 BCrypt 인증 뒤 RS256 토큰을 발급합니다. 15분 만료와 폐기 목록, 계정 자격 버전을 검사합니다. 키와 폐기 상태는 프로세스 메모리에 있으며 운영에도 적용하고 공개 HTTPS 인증을 검증했습니다.”

**서태웅 대본:** “기존 화면은 폼과 JSESSIONID를 그대로 사용합니다. 새 JWT는 API 응답으로만 전달하고 클라이언트가 Authorization 헤더에 넣습니다. 현재 화면에 JWT 저장이나 자동 갱신 UI를 넣지는 않았습니다. 쿠키 전송 방식과 JWT 토큰 형식을 구분하겠습니다.”

일반 원리 참고: [Spring Security 6.5 JWT Resource Server](https://docs.spring.io/spring-security/reference/6.5/servlet/oauth2/resource-server/jwt.html). 라이브러리 원리를 확인하는 자료이며 Campus 동작의 근거는 실제 소스와 테스트이다.


## 최신 운영 확인 (2026-12-02 KST)

운영 배포 및 공개 HTTPS 세션·JWT 인증 검증을 완료했다. 이전의 로컬 단계 검증 기록 이후 **전체 격리 테스트 161개**를 실행하여 모두 통과했다. 구체적인 응답 상태, 백업 및 미검증 범위는 [운영 인증 검증 결과](PRODUCTION_AUTH_VERIFICATION.md)를 기준으로 설명한다. 초기 선택 테스트 43개 기록은 당시 범위이며 전체 테스트 수를 뜻하지 않는다.
