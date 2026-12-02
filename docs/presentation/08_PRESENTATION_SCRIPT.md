> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 기술 발표 구어체 대본

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 발표의 기준

총 12~15분을 가정한 제안 대본이다. 수업에서 정한 시간이 있으면 기능별 설명을 줄이되 인증·소유권·DB 관계·프론트 연결 설명은 유지한다. 이는 확정된 교수님 시간 규정이 아니다. 화면 시연보다 파일과 함수·쿼리 조건을 보여 주는 데 비중을 둔다.

## 0분부터 1분 공동 소개

최승주: “동양미래대학교 컴퓨터소프트웨어공학과의 대학생활 통합 관리 플랫폼 Campus입니다. 저는 조장과 백엔드를 맡고, 서태웅 팀원은 프론트엔드를 맡았습니다. 오늘은 기능 실행보다 요청이 어떤 코드와 DB를 거쳐 처리되는지 설명하겠습니다.”

서태웅: “브라우저 화면은 별도 React 앱이 아니라 서버 Mustache 템플릿과 JavaScript로 구성되어 있습니다. 대부분은 폼과 HTML이고, 달력과 채팅 같은 일부 기능은 JSON이나 SSE를 사용합니다.”

## 1분부터 3분 구조와 데이터베이스 최승주

“요청은 Cloudflare Tunnel을 통해 Mac mini의 루프백 Tomcat으로 들어옵니다. Security 필터 다음 Controller가 요청을 받고 Service가 검증·트랜잭션을 담당합니다. Repository는 JPA로 H2에 연결합니다. 현재 실제 DB는 H2 2.3.232이고 애플리케이션 테이블은 18개입니다.”

“중심은 APP_USER, COURSE, WORK_ITEM과 팀 관련 테이블입니다. 과제·시험·할 일·개인 행사는 WORK_ITEM의 kind로 묶었습니다. 팀 참여는 TEAM_MEMBER로 N:M을 풀었고 사용자와 팀 조합 UNIQUE가 있습니다. USER_PREFERENCES.ID처럼 논리적으로 연결하지만 FK가 없는 부분도 있어 ERD에서는 점선으로 구분했습니다.”

열 파일: [1번 구조](01_SYSTEM_ARCHITECTURE.md), [3번 실제 ERD](03_DATABASE_DESIGN.md).

## 3분부터 5분 로그인과 소유권 최승주

“GET 로그인 화면은 AuthController가 만들지만 POST 로그인은 SecurityConfig의 formLogin이 처리합니다. UserDetailsService가 이메일을 정규화해서 조회하고 Spring Security가 BCrypt로 확인합니다. 인증 후에는 서버 세션을 쓰고, 비밀번호 변경에 대비해 자격 버전도 확인합니다.”

“개인 일정은 요청에서 ownerId를 받지 않습니다. Principal로 현재 계정을 구하고 findByIdAndOwnerId로 조회합니다. 다른 사람의 ID를 넣으면 찾을 수 없는 항목으로 처리됩니다. 수업 연결도 본인 수업만 허용합니다.”

[SecurityConfig.java 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26) / [PlannerService.java 24행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L24)

## 5분부터 7분 폼과 달력 연결 서태웅

“템플릿의 input name은 Java DTO 필드와 맞춥니다. CSRF hidden 값은 공통 partial에서 제공하고, 채팅 JSON에서는 헤더로 옮깁니다. 화면에서 입력을 제한하더라도 서버 검증은 별도로 유지합니다.”

“캘린더의 events 콜백이 start와 end, filter를 API로 보냅니다. 이전 요청은 취소하고 늦은 응답은 sequence로 무시합니다. 응답이 로그인 HTML로 바뀔 수 있어 상태와 content-type을 함께 확인합니다. FullCalendar의 종일 end는 제외 범위라 서버에서 종료일을 하루 더한 값으로 변환합니다.”

[calendar.js 49행](../../src/main/resources/static/js/calendar.js#L49) / [IntegratedCalendarService.java 87행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L87)

## 7분부터 9분 팀 협업과 채팅 공동

최승주: “팀에 속한 사용자만 작업을 다루고 담당자도 현재 팀원인지 확인합니다. 탈퇴와 배정이 동시에 일어날 수 있어 쓰기 경로에서 팀 행을 잠급니다. 일부 잠금이 있다고 개인 일정의 모든 동시 편집 충돌까지 해결한 것은 아닙니다.”

서태웅: “채팅 전송은 POST JSON, 수신은 EventSource/SSE입니다. DB에서 저장한 메시지를 서버가 주기적으로 읽어 전달합니다. 전송 응답과 SSE가 중복 도착할 수 있어 브라우저는 ID Set으로 한 번만 표시하고 내용은 textContent로 출력합니다.”

[TeamService.java 28행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L28) / [chat.js 15행](../../src/main/resources/static/js/chat.js#L15)

## 9분부터 11분 학사 캐시와 학습계획 최승주

“학사일정은 화면 요청마다 학교 사이트를 수집하지 않고 배치가 검증된 원문에서 수집합니다. 수집 단계와 DB 반영 단계를 나누고, 실패했을 때 기존 정상 데이터를 남깁니다. 수집한 일정 내용이 바뀌면 변경 이력도 저장합니다.”

“학습 자동 분할은 AI가 아니라 15분 단위로 후보를 찾는 규칙 기반 코드입니다. 수업과 기존 학습을 피해서 요청한 횟수를 다 채우지 못하면 트랜잭션을 롤백합니다. AI 추천은 별도 로컬 Ollama 기능이고 일정을 자동 수정하지 않습니다.”

## 11분부터 12분 한계와 검증 공동

“개인화 CSV와 연간 JSON 캐시는 정규화보다 구현·캐시 목적을 우선한 부분입니다. 이력의 논리 참조와 일반 편집 충돌 처리도 개선할 수 있습니다. 현재 운영 외부 API·메일·AI가 모두 성공한다고 주장하지 않고 코드 구현과 실제 확인 범위를 구분했습니다.”

“이번 발표 자료를 만들 때는 운영을 멈추거나 코드를 바꾸지 않았습니다. 실제 DB는 읽기 전용 복사본으로 확인했고, 일관된 트랜잭션 스냅샷 보장에는 제한이 있습니다. 앞선 격리 테스트 151개 통과와 운영 전체 E2E는 다른 증거입니다.”

## 남은 시간에 선택할 기능별 짧은 대본

### F01 회원가입과 비밀번호 저장

> 회원가입 요청은 먼저 DTO에서 검증합니다. 그다음 서비스에서 이메일 중복과 대학 ID를 확인하고, 비밀번호를 BCrypt로 해시해서 저장합니다. BCrypt는 나중에 원문으로 복호화하는 방식이 아니라 입력 비밀번호와 저장 해시를 비교하는 방식입니다.

코드 이동: [AccountService.java 20행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L20)

### F02 세션 로그인과 로그아웃

> 로그인 화면은 Controller가 만들지만 POST 로그인 처리는 Spring Security 필터가 담당합니다. 사용자 조회는 UserDetailsService로 연결하고, 성공하면 세션에 사용자 인증 상태와 자격 버전을 둡니다. 따라서 JWT를 브라우저 저장소에 보관하는 구조는 아닙니다.

코드 이동: [SecurityConfig.java 23행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L23)

### F03 프로필과 소속 대학 변경

> 프로필 수정에는 요청에서 사용자 ID를 받지 않고 로그인한 계정을 사용합니다. 기존 Entity의 이름과 대학을 바꾸면 트랜잭션이 끝날 때 JPA가 변경을 DB에 반영합니다. 대학을 바꿔도 개인 일정은 그대로입니다.

코드 이동: [AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42)

### F04 대학 검색과 카탈로그 관리

> 학교 검색은 공개 API입니다. 대학 목록에 있다고 모두 학사일정이 자동 연동되는 것은 아니고, 별도의 지원 상태를 반환합니다. 검색어는 바인딩하고 LIKE 특수문자도 처리하며, 브라우저는 늦게 도착한 예전 검색 결과를 무시합니다.

코드 이동: [UniversityCatalogService.java 33행](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L33)

### F05 수업 시간표 CRUD와 시간 충돌 검사

> 한 수업 행은 매주 한 번의 시간 구간입니다. 예를 들어 화요일과 목요일에 같은 과목이 있으면 두 행으로 등록합니다. 저장 전에는 같은 사용자의 같은 요일 수업과 시간이 겹치는지 확인합니다.

코드 이동: [PlannerService.java 30행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L30)

### F06 과제 시험 할 일 개인 일정 CRUD

> 과제와 시험을 서로 다른 테이블에 저장하지 않고 WORK_ITEM에 kind를 두었습니다. 공통인 제목과 마감, 상태를 재사용합니다. 조회할 때는 일정 ID만 쓰지 않고 ownerId도 함께 조건에 넣어 다른 사람의 일정에 접근하지 못하게 합니다.

코드 이동: [PlannerService.java 45행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L45)

### F07 팀 생성 참가와 구성원 권한

> TEAM_MEMBER가 사용자와 팀 사이의 다대다 관계를 풀어줍니다. 팀장은 TEAM의 owner로 구분하고, 팀원 탈퇴와 작업 배정이 동시에 일어날 수 있어 쓰기 작업은 공통 팀 행을 잠그도록 되어 있습니다.

코드 이동: [TeamService.java 61행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L61)

### F08 팀 작업 칸반 상태 댓글과 활동 이력

> 댓글은 별도 댓글 테이블이 아니라 TEAM_ACTIVITY에 기록합니다. 작업을 삭제해도 당시 제목과 작성자 이름은 남습니다. 그래서 작업 ID는 외래 키로 강제하지 않고 논리적 연결로 보관합니다.

코드 이동: [TeamService.java 79행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L79)

### F09 팀 채팅 JSON 전송과 SSE 수신

> 채팅은 WebSocket이 아니라 POST와 SSE 조합입니다. 메시지는 먼저 DB에 저장하고 서버가 1초마다 새 행을 읽어 브라우저에 보냅니다. 연결 중에도 로그인 상태와 팀 소속을 다시 검사합니다.

코드 이동: [ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44)

### F10 통합 대시보드

> 대시보드는 별도 집계 테이블을 읽는 게 아니라 기존 개인·팀·학습 서비스를 호출해 화면 데이터를 만듭니다. 구현은 단순하지만 같은 데이터를 반복 조회할 여지가 있어 규모가 커지면 쿼리 수를 확인해야 합니다.

코드 이동: [DashboardController.java 21행](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L21)

### F11 통합 캘린더와 JSON 이벤트 피드

> DB의 종일 일정 종료일은 포함하는 날짜지만 FullCalendar의 end는 제외입니다. 그래서 피드에서는 마지막 날의 다음 날을 end로 보냅니다. 시간이 있는 일정은 +09:00을 붙여 한국 시간이라는 점을 명시합니다.

코드 이동: [IntegratedCalendarService.java 78행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L78)

### F12 공식 학사일정 동기화와 변경 이력

> 학사일정은 요청할 때마다 학교 사이트를 크롤링하지 않습니다. 배치가 공식 원문을 수집해 DB에 저장하고 화면은 캐시를 읽습니다. 수집이 실패하거나 결과가 비정상이면 기존 정상 일정을 유지하도록 했습니다.

코드 이동: [CalendarSyncService.java 51행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L51)

### F13 특일정보 연간 캐시

> 공휴일은 HOLIDAY_YEAR_CACHE에 연도별 JSON으로 저장합니다. 원본 데이터의 관계형 정규화보다 캐시 교체를 우선한 구조라서 이벤트별 검색에는 한계가 있습니다. 예시 데이터와 공식 데이터를 구분하는 값도 별도로 확인합니다.

코드 이동: [HolidayService.java 43행](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L43)

### F14 학습계획 CRUD와 공강 기반 자동 분할

> 이 자동 분할은 AI가 아니라 규칙 기반입니다. 7일 동안 15분 단위 후보를 확인하고 수업과 기존 학습 세션을 피합니다. 요청한 횟수를 모두 배치하지 못하면 예외를 던져 중간 저장을 롤백합니다.

코드 이동: [StudyPlanService.java 30행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L30)

### F15 팀 공통 공강

> 현재 팀원의 수업과 학습 세션을 합쳐 모두 비어 있는 구간을 계산합니다. 다만 마감 일정이나 이동 시간을 모두 고려한 일정 최적화로 설명하면 안 됩니다.

코드 이동: [StudyPlanService.java 34행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L34)

### F16 알림 파생과 읽음 상태

> 알림 테이블에 모든 알림 내용을 쌓는 방식은 아닙니다. 현재 업무에서 알림을 만들고, DB에는 어떤 알림을 읽었는지 사용자별 키만 저장합니다. 그래서 같은 일정도 마감이 바뀌면 새 알림으로 보일 수 있습니다.

코드 이동: [NotificationService.java 44행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L44)

### F17 화면 위젯과 알림 개인화

> 개인화 설정의 PK는 사용자 ID를 그대로 넣지만 DB 외래 키는 없습니다. 위젯 순서는 CSV라서 구현은 간단하지만 위젯별 관계형 검색에는 불리합니다. 다크 모드는 별도로 브라우저에 저장합니다.

코드 이동: [PreferencesService.java 18행](../../src/main/java/kr/ac/unilife/service/PreferencesService.java#L18)

### F18 계정 복구 코드와 메일 링크

> 복구 코드는 SecureRandom으로 생성하고 DB에는 SHA-256 해시만 저장합니다. 비밀번호를 바꾸면 자격 버전을 올려 기존 세션도 검사에서 탈락하도록 합니다. 메일 발송은 외부 작업이므로 DB 트랜잭션과 분리합니다.

코드 이동: [RecoveryService.java 47행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L47)

### F19 학교 지역 날씨 조회

> 날씨는 학교가 속한 대표 지역의 Open-Meteo 예보입니다. 사용자 GPS를 수집하거나 캠퍼스 현장 관측을 하는 것은 아닙니다. 30분 캐시가 있고 갱신 실패 상태를 화면에 전달합니다.

코드 이동: [WeatherService.java 20행](../../src/main/java/kr/ac/unilife/weather/WeatherService.java#L20)

### F20 로컬 AI 학습 추천

> AI 추천은 이미 저장된 본인 미완료 일정 일부만 로컬 Ollama로 보냅니다. 응답은 그대로 믿지 않고 일정 ID와 중복, 분량을 검사합니다. 추천은 화면에 보여줄 뿐 실제 일정을 자동 변경하지 않습니다.

코드 이동: [RecommendationService.java 26행](../../src/main/java/kr/ac/unilife/service/RecommendationService.java#L26)

### F21 운영 상태와 배포 소스 열람

> 소스 뷰어는 사용자가 입력한 경로로 서버 파일을 직접 여는 기능이 아닙니다. 배포할 때 만든 허용 목록 ZIP만 읽습니다. 운영 상태 화면도 지정된 관리자에게만 열리고 서버를 수정하는 기능은 없습니다.

코드 이동: [SourceLibrary.java 42행](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L42)

## 모르는 질문을 받았을 때

“그 부분은 이번 분석에서 확인하지 못했습니다. 현재 코드에서 확인한 범위는 여기까지이고, 실제 동작 검증이 필요한 부분은 별도로 구분했습니다.”라고 답한다. 설계 동기를 묻는 경우 “코드에서 확인되는 효과는 이렇지만 최초 선택 동기를 별도로 확인한 것은 아닙니다.”라고 설명한다.


## 3레이어 구조 점검 및 로컬 수정 (2026-12-02)

Campus는 논리적으로 표현(Controller), 업무(Service), 영속(Repository/JPA) 계층으로 구성한다. 이것은 물리 서버 3대의 3티어 배포를 뜻하지 않는다. Entity는 저장할 도메인 모델이며 별도의 네 번째 처리 단계라고 설명할 필요는 없다. 인증은 Controller 앞의 Security 필터에서 처리할 수 있다.

대시보드가 TaskRepository와 MemberRepository를 직접 호출하던 예외를 확인하여 `TeamService.dashboardTasks(email,today)`로 이동했다. Controller는 Service 결과를 `briefTeam` Model에 넣는다. 조회 조건(본인에게 배정, 오늘 또는 지난 마감, 미완료, 현재 팀 소속), 정렬과 title/url 필드는 유지한다. 새 Service 메서드에는 읽기 전용 트랜잭션을 명시했다.

```mermaid
flowchart LR
 B[브라우저] --> C[표현 계층: DashboardController]
 C --> S[업무 계층: TeamService.dashboardTasks]
 S --> T[영속 계층: TaskRepository]
 S --> M[영속 계층: MemberRepository]
 T --> DB[(H2)]
 M --> DB
```

근거: [DashboardController.java L29](../../src/main/java/kr/ac/unilife/web/DashboardController.java), [TeamService.java L90](../../src/main/java/kr/ac/unilife/service/TeamService.java). 회귀 검증: [DashboardLayeringTest](../../src/test/java/kr/ac/unilife/DashboardLayeringTest.java)는 마감·완료·현재 팀 소속 조건과 모든 웹 Controller의 Repository 필드 의존 부재를 검사한다. 이 검사는 계층 설계 전체를 형식적으로 증명하거나 운영 E2E를 대신하지 않는다.

**배포 상태:** 변경은 운영 서버에도 배포했다. DB Entity 변경은 없으며 세션·JWT 로그인 검증을 완료했다. 발표 시 이 차이를 구분한다. 기존의 '소스 변경 없음' 기록은 이전 읽기 전용 분석 단계에 대한 기록이며 이번 승인된 수정에는 적용하지 않는다.

**최승주:** “Controller는 HTTP 입력과 응답, Service는 업무 규칙, Repository는 DB 접근을 담당합니다. 대시보드의 직접 Repository 호출을 Service로 옮겨 이 경계를 정리했습니다. 기존 결과와 권한 조건은 유지했고 운영에도 배포하고 공개 HTTPS 인증을 검증했습니다.”

**서태웅:** “화면과 요청 형식은 같고 Controller가 Model을 만들어 Mustache에 전달합니다. 3레이어는 코드 책임 분리이며 서버를 세 대 운영한다는 뜻은 아닙니다.”


## 세션 인증과 JWT 비교 보완 (2026-12-02)

**확인 사실:** Campus는 Spring Security 폼 로그인, 서버 세션, JSESSIONID 쿠키를 사용한다. JWT 발급·Bearer 인증은 이번 로컬 소스에 추가했고, 갱신 토큰과 분산 세션 저장소는 없다. **해석:** 아래 선택 이유는 현재 코드와 배포 구조에 적합한 이유이다. 당시 팀의 의사결정 기록을 확인한 것으로 표현하지 않는다.

| 항목 | 현재 세션 방식의 장점과 부담 | JWT를 도입할 때의 장점과 부담 |
|---|---|---|
| 현재 구조와의 연결 | 같은 Spring Boot 앱이 Mustache 화면과 API를 제공하고 formLogin을 활용한다. 별도 토큰 발급·갱신 로직을 추가할 필요가 적다. | 독립 클라이언트·API 등에서 여러 서버의 서명 검증에 활용할 수 있다. 발급·키 관리와 검증 설계가 필요하다. |
| 인증 상태 | 서버가 인증 상태를 관리하고 브라우저에는 세션 식별자를 전달한다. 세션 저장 공간과 수명 관리가 필요하다. | 서명 토큰의 클레임을 검증한다. 일반적인 서명 JWT는 내용의 기밀성을 보장하지 않는다. |
| 로그아웃·계정 변경 | 기본 로그아웃은 현재 세션을 무효화한다. Campus는 후속 요청에서 자격 버전을 대조한다. | 만료 전 강제 폐기는 denylist, 버전 조회, 짧은 만료와 갱신 정책 등을 별도로 설계해야 한다. |
| 확장 | 여러 앱 인스턴스에서는 공유 세션 또는 고정 라우팅과 장애 정책을 검토한다. 현재 분산 세션 구현은 없다. | 검증 서버가 서명을 확인하도록 구성할 수 있다. 갱신·폐기와 업무 권한 조회까지 모두 무상태가 된다는 뜻은 아니다. |
| 브라우저 보안 | 자동 전송 쿠키 때문에 CSRF 대책이 필요하다. HttpOnly·SameSite=Lax 및 public 프로필의 Secure 설정이 있다. | 쿠키에 담으면 CSRF 대책을 검토한다. JavaScript 저장소에 두면 XSS에 의한 토큰 접근을 고려한다. JWT 자체가 보안 우위를 보장하지 않는다. |

**최승주 40초 설명:** “Campus는 화면과 API를 같은 Spring Boot 앱에서 제공하고 Spring Security 폼 로그인을 사용합니다. 현재 구조에서는 서버 세션으로 인증 상태를 관리하면 별도 토큰 발급과 갱신 로직을 추가하지 않고 연결할 수 있습니다. 로그아웃과 비밀번호 변경 후 자격 버전 확인도 서버에서 관리합니다. 다만 세션 저장 비용과 다중 서버에서의 공유 문제가 있고, JWT도 도입하면 만료와 폐기 정책이 필요합니다. 당시 의사결정 기록을 확인한 것은 아니며, 현재 구조에 적합한 이유를 설명드린 것입니다.”

**서태웅 25초 설명:** “화면은 폼으로 이메일과 비밀번호를 보내고, 이후 브라우저가 JSESSIONID 쿠키를 전달합니다. 프론트엔드에서 JWT를 저장하거나 갱신하지 않습니다. 쿠키는 전달 수단이고 JWT는 토큰 형식이므로 JWT도 쿠키에 담을 수 있습니다. 인증 정보의 보관 방식과 전송 방식을 구분해서 설명하겠습니다.”

실제 코드 근거: [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java), [SecurityConfig.java L31](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java), [AccountService.java L36](../../src/main/java/kr/ac/unilife/service/AccountService.java), [CredentialVersionFilter.java L18](../../src/main/java/kr/ac/unilife/config/CredentialVersionFilter.java), [application.properties L10](../../src/main/resources/application.properties), [application-public.properties L4](../../src/main/resources/application-public.properties), [csrf.mustache L1](../../src/main/resources/templates/partials/csrf.mustache).

일반 원리 참고: [Spring Security 6.5 세션 관리](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/session-management.html), [Spring Security 로그아웃](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html), [OWASP JWT 지침](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html). 외부 자료는 일반 원리를 설명하며 Campus의 구현 증거를 대신하지 않는다.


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
