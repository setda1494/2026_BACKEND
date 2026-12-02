> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 시스템 아키텍처와 분석 기준

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 발표 자료 읽는 순서

1. [9번 빠른 복습](09_QUICK_REVIEW.md)으로 전체 구조를 먼저 잡는다.
2. [2번 코드 해설](02_SOURCE_CODE_GUIDE.md)에서 실제 파일을 함께 연다.
3. [3번 DB 설계](03_DATABASE_DESIGN.md)와 [4번 API](04_API_SPECIFICATION.md)를 연결한다.
4. 담당별 [백엔드](05_BACKEND_STUDY_GUIDE.md)·[프론트엔드](06_FRONTEND_STUDY_GUIDE.md)를 공부하고 [질의응답 50문항](07_EXPECTED_QNA.md)으로 확인한다.
5. [8번 대본](08_PRESENTATION_SCRIPT.md)과 [10번 팀 안내](10_TEAM_PRESENTATION_GUIDE.md)를 사용해 서로 설명한다.

## 기술 스택과 근거

| 구분 | 확인한 구성 | 실제 소스 |
| --- | --- | --- |
| 언어·빌드 | Java 21 · Gradle Wrapper 8.14.3 | [build.gradle 8행](../../build.gradle#L8) / [gradle-wrapper.properties 4행](../../gradle/wrapper/gradle-wrapper.properties#L4) |
| 애플리케이션 | Spring Boot 3.5.16 / Spring MVC | [build.gradle 3행](../../build.gradle#L3) |
| HTML View | Mustache · jmustache 1.16 | [build.gradle 12행](../../build.gradle#L12) |
| ORM·DB | JPA / Hibernate 6.6.53.Final / H2 2.3.232 | [build.gradle 13행](../../build.gradle#L13) |
| 인증 | Spring Security 6.5.11 / BCrypt / 서버 세션 | [SecurityConfig.java 16행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L16) |
| 서버 | 내장 Tomcat 10.1.55 · 127.0.0.1:8080 | [application.properties 2행](../../src/main/resources/application.properties#L2) |
| 프론트엔드 | HTML·CSS·순수 JavaScript / FullCalendar 6.1.20 / Luxon 3.7.2 | [calendar.mustache 4행](../../src/main/resources/templates/calendar.mustache#L4) |

버전 중 JPA 구현·서버·Security·jmustache·H2는 현재 실행 JAR `BOOT-INF/lib`의 파일명으로 확인했다. 프론트엔드에 React·Vue·별도 Node 웹 서버는 없으며 Maven 프로젝트도 아니다.

## 전체 시스템 아키텍처

```mermaid
flowchart TB
 B["브라우저 HTML 폼과 JavaScript"] -->|HTTPS| T["Cloudflare Tunnel"]
 T --> C["루프백 8080 내장 Tomcat"]
 C --> S["Spring Security 필터"]
 S --> M["Spring MVC Controller"]
 M --> V["Model과 Mustache HTML"]
 V --> B
 M --> L["Service 업무 검증과 트랜잭션"]
 L --> R["Spring Data JPA Repository"]
 R --> H[("H2 파일 DB PUBLIC")]
 L --> X["고정 학교 원문 KASI Open-Meteo"]
 L --> O["로컬 Ollama 11434"]
 L --> E["선택 SMTP 메일"]
 M -->|JSON 또는 SSE| B
```

학교·특일 배치는 읽기 화면과 별도로 실행된다. 날씨·AI·SMTP의 실제 현재 가용성은 코드의 존재와 별개다.

## 디렉터리 구조도

```mermaid
flowchart LR
 R["프로젝트 루트"] --> J["src/main/java/kr/ac/unilife"]
 J --> C["config 인증 보안 시간 프로필"]
 J --> W["web 요청 DTO 공통 View 예외"]
 J --> S["service 개인 팀 학습 복구"]
 J --> D["domain Entity Repository enum"]
 J --> A["calendar 학사 수집 조회 이력"]
 J --> H["holiday 특일 캐시 배치"]
 J --> F["weather 날씨"]
 R --> U["src/main/resources"]
 U --> T["templates Mustache와 partials"]
 U --> V["static CSS JS vendor 이미지"]
 U --> P["application properties와 대학 CSV"]
 R --> X["src/test Java JS Python fixture"]
 R --> S2["scripts 실행 검증 백업"]
 R --> D2["docs 기획 검증 발표"]
 R --> Z["build data output 도구 런타임"]
```

| 루트 항목 | 역할과 분석 범위 |
| --- | --- |
| .env.example | 환경변수 형식 예시. 실제 운영 비밀 값 아님. |
| .git | Git 메타데이터. 커밋이 없는 현재 상태. |
| .gitignore | 도구·DB·비밀·산출물 추적 제외 |
| .gradle | 프로젝트 빌드 캐시 |
| .gradle-user-home | 전용 Gradle 캐시 |
| .runtime | 비공개 런타임 설정과 불변 실행 JAR. 비밀 파일 내용 제외. |
| .tools | 프로젝트 전용 JDK·빌드/터널 도구 |
| README.md | 프로젝트 개요 및 실행 안내. 오래된 범위 설명은 현재 코드와 대조. |
| build | 컴파일 산출물·JAR·테스트 결과 |
| build.gradle | 의존성·테스트·소스 번들 태스크 |
| data | H2 파일 저장소. 운영 행은 자료에 포함하지 않음. |
| docs | 기획·요구사항·검증·발표 문서 |
| gradle | Wrapper 설정·JAR |
| gradle.properties | Gradle 실행 속성 |
| gradlew | Unix Wrapper 실행기 |
| gradlew.bat | Windows Wrapper 실행기 |
| output | 기존 실행·배포·검증 증거. 운영 로그나 계정 값은 복사하지 않음. |
| scripts | 실행·배포 보조·검증·백업 도구 |
| settings.gradle | 프로젝트 이름 |
| src | 실제 운영 소스·리소스와 테스트 |

## 실행과 배포 구조

[run-configured.py 79행](../../scripts/run-configured.py#L79) / [run-tunnel.py 17행](../../scripts/run-tunnel.py#L17) / [PublicConfig.java 6행](../../src/main/java/kr/ac/unilife/config/PublicConfig.java#L6)

`run-configured.py --public`은 공개 프로필을 설정하고 빌드 JAR를 SHA-256 이름의 `.runtime/server-<해시>.jar`로 보관한 뒤 `execve`한다. 현재 프로세스 cwd와 `lsof`에서 `data/unilife.mv.db` 사용을 확인했다. `run-tunnel.py`는 토큰 파일을 읽는 cloudflared를 실행하며 이 스크립트 자체는 DNS나 자동 실행 서비스를 등록하지 않는다. 별도로 설치된 `local.campus.app` 및 `local.campus.tunnel` LaunchAgent 설정 파일에는 RunAtLoad·KeepAlive가 true이고 작업 디렉터리가 이 프로젝트로 지정되어 있다. 이는 plist 관측이며 두 에이전트의 현재 loaded 상태까지 검증한 것은 아니다. 공개 프로필은 HTTPS URL과 루프백 바인딩, Secure 쿠키, 프록시 헤더 설정을 사용한다.

예약 시간의 코드 기본값은 학사 KST 04:00, 특일 KST 04:15이다. 현재 비공개 환경변수의 값이나 다음 예약 발화 성공은 읽지 않았다. 스크립트나 README의 예전 ‘자동 실행 미등록’ 설명을 현재 운영 상태로 그대로 옮기지 않는다.

## 실제 구현과 미구현 구분

| 구현 범위 | 판단 |
| --- | --- |
| 회원가입과 비밀번호 저장 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 세션 로그인과 로그아웃 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 프로필과 소속 대학 변경 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 대학 검색과 카탈로그 관리 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 수업 시간표 CRUD와 시간 충돌 검사 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 과제 시험 할 일 개인 일정 CRUD | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 팀 생성 참가와 구성원 권한 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 팀 작업 칸반 상태 댓글과 활동 이력 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 팀 채팅 JSON 전송과 SSE 수신 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 통합 대시보드 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 통합 캘린더와 JSON 이벤트 피드 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 공식 학사일정 동기화와 변경 이력 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 특일정보 연간 캐시 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 학습계획 CRUD와 공강 기반 자동 분할 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 팀 공통 공강 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 알림 파생과 읽음 상태 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 화면 위젯과 알림 개인화 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 계정 복구 코드와 메일 링크 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 학교 지역 날씨 조회 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 로컬 AI 학습 추천 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |
| 운영 상태와 배포 소스 열람 | 소스 구현 확인. 운영 E2E 전체를 새로 실행한 의미는 아님. |

미구현·개선 범위: OAuth 로그인, 이메일 소유 검증 가입, 계정 탈퇴, 팀장 위임, 학기·휴강 예외, 일반 목록 서버 페이지네이션, 모든 Entity의 낙관적 잠금, WebSocket·메시지 브로커·분산 세션, MySQL/Flyway 운영 전환, 자동 정기 백업·복구 성공 보장은 확인되지 않았다. 채팅의 ID 커서 50건과 대학 검색 첫 30건 제한은 존재하므로 ‘모든 기능에 페이지 제한이 전혀 없다’고 말하면 안 된다.

## 현재 검증과 한계

- 현재 다시 확인: PID·JAR 해시·소스 221개 일치, 메타데이터 18테이블·134컬럼·20FK·10UNIQUE·55인덱스.
- DB는 실행 중 원본의 별도 파일 복사본을 ACCESS_MODE_DATA=r 및 IFEXISTS로 열었다. 원본 JDBC 접속·쓰기·재시작은 하지 않았다. 일관된 트랜잭션 시점 보장은 없다.
- 같은 대화의 앞선 제출 문서 작업에서 격리 복사본 `test bootJar` 및 JUnit 151개가 통과했다. 이 발표 자료 작업에서 애플리케이션 테스트를 새로 실행하지 않았으며 결과를 이번 새 실행으로 표현하지 않는다.
- 공개 로그인·대학 API 관측도 앞선 작업 증거다. 현재 이 문서 작성만으로 인증 후 실제 CRUD, 외부 API·메일·AI·SSE·복구·부하 성능을 재검증하지 않았다.
- 97개 운영 Java 파일, 32개 Java 테스트와 리소스·실행 스크립트 목록을 분석했다. minified vendor 라이브러리는 모든 내부 함수를 해설하는 대신 버전·역할·호출 지점을 범위로 삼았다. 비밀 파일과 운영 데이터 행은 전수 읽기 대상에서 제외했다.


## 로그인 방식 한눈에

Campus는 **이메일·비밀번호 폼 로그인 + 서버 세션 인증**을 사용한다. Spring Security의 `formLogin`이 `POST /login`을 처리하고 BCrypt로 저장 해시와 입력 비밀번호를 검증한다. 로그인한 인증 상태는 서버 세션에 저장하고 브라우저는 `JSESSIONID` 세션 ID 쿠키로 해당 세션을 식별한다. 기존 화면은 세션을 유지하며 로컬에 별도 JWT API를 추가했다(운영 적용 완료). 폼은 로그인 입력을 전송하는 방식이고, 쿠키와 세션은 인증 상태를 유지하는 방식이다. 비활성 세션 만료 기본 설정은 30분이다.

근거: `config/SecurityConfig.java:17–28`, `templates/login.mustache:7`, `application.properties:10–12`. 2026년 12월 2일 로컬 `GET /login` 응답 200과 `JSESSIONID` 쿠키 이름을 확인했다. 쿠키 값이나 사용자 비밀번호는 기록하지 않았다.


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


## Postman 네이티브 검수와 도구·라이브러리 보완 (2026-12-02)

Postman Desktop 12.39.2 Local Runner에서 실제 원본 가져오기·v3 YAML 전환·15개 요청 전체 실행을 확인했다. 테스트 30개 통과, 실패·오류·건너뜀 0개이다. 도구·인증·라이브러리와 실제 버전은 [TOOLS_AUTH_LIBRARIES.md](TOOLS_AUTH_LIBRARIES.md), 앱 실행 근거와 로컬 매니페스트 수정은 [POSTMAN_NATIVE_VERIFICATION.md](POSTMAN_NATIVE_VERIFICATION.md)를 참고한다. Gmail SMTP는 현재 535/5.7.8 인증 거부로 미해결이며, 메일 수신 성공으로 표현하지 않는다.
