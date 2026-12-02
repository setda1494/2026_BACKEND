> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# 최승주 백엔드 담당 상세 학습 자료

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 담당과 학습 목표

백엔드 담당자는 최승주 20231549이다. 이 분담은 사용자 제공 정보에 따른 발표·학습 역할이며 개별 코드의 실제 작성 이력을 증명하지 않는다. 목표는 ‘기능이 된다’에서 끝나지 않고 요청부터 권한 검사·트랜잭션·DB·화면 응답까지 파일을 열어 설명하는 것이다.

## 기초부터 읽는 순서

### 1. Java 클래스·record·enum

클래스는 상태와 동작, record는 값 전달 형태, enum은 허용된 종류를 나타낸다. WorkItem은 Entity, ItemForm은 record, Kind·Priority·Progress는 enum이다.

근거: [Forms.java 24행](../../src/main/java/kr/ac/unilife/web/Forms.java#L24)

자기 점검: ItemForm의 courseId가 null일 때와 유효하지 않은 본인 외 수업 ID일 때를 구분해 설명한다.

### 2. Spring Bean과 생성자 주입

@Service·@Controller·@Configuration 같은 선언과 생성자 인자를 따라 의존성을 확인한다. Bean 생성과 매 요청마다 객체를 new하는 코드를 구분한다.

근거: [PlannerService.java 20행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L20)

자기 점검: PlannerService의 의존성을 사용처와 연결하고 Clock을 주입받는 효과를 설명한다.

### 3. HTTP와 MVC 바인딩

@PathVariable은 경로, @RequestParam은 query/form 매개변수, @ModelAttribute는 폼 객체, @RequestBody는 JSON을 받는다. @ResponseBody는 화면 이름이 아니라 응답 본문 직렬화로 연결한다.

근거: [ChatController.java 29행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L29)

자기 점검: 같은 팀 채팅에서 HTML 폼 /chat과 JSON /messages가 각각 어떤 응답을 주는지 설명한다.

### 4. 형식·업무·DB 검증의 세 층

DTO는 길이·필수·이메일 형태, Service는 시간 충돌·소유권·멤버십, DB는 PK·FK·UNIQUE를 담당한다. 한 층의 검증이 다른 층을 모두 대신하지 않는다.

근거: [PlannerService.java 30행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L30)

자기 점검: 필수 입력 누락, 다른 사용자 수업 선택, EMAIL UNIQUE 충돌을 각각 어느 층이 막는지 찾는다.

### 5. 인증 필터와 인가

POST 로그인은 필터가 처리하고 성공 시 세션 자격 버전을 기록한다. 개인 데이터는 owner 조건, 팀 데이터는 member 조건, 관리 작업은 owner 또는 관리자 목록을 별도로 확인한다.

근거: [SecurityConfig.java 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26)

자기 점검: AuthController에 POST /login이 없는 이유를 실제 파일로 보여 준다.

### 6. JPA 관계와 조회

ManyToOne LAZY, nullable 관계, IDENTITY, 문자열 enum, EntityGraph 및 조건 조회를 비교한다. 모든 *_ID가 JPA 관계인 것은 아니다.

근거: [WorkItem.java 11행](../../src/main/java/kr/ac/unilife/domain/WorkItem.java#L11)

자기 점검: WORK_ITEM.COURSE_ID의 선택 관계와 ACADEMIC_CHANGE.EVENT_ID 논리 관계를 구분한다.

### 7. 트랜잭션·변경 감지·flush

@Transactional 안의 관리 Entity 변경은 커밋 시 반영될 수 있다. saveAndFlush는 즉시 DB 동기화를 요구하지만 곧바로 영구 커밋을 뜻하지 않는다. checked 예외 롤백 옵션과 프록시 경계를 실제 annotation으로 확인한다.

근거: [AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42)

자기 점검: 프로필 수정에 users.save 호출이 없어도 변경되는 과정을 설명한다.

### 8. 동시성·잠금의 범위

팀 행과 사용자 행의 PESSIMISTIC_WRITE, JVM ReentrantLock, synchronized, Semaphore는 대상과 범위가 다르다. @Version이 없으므로 전체 편집 충돌을 검출한다고 말하지 않는다.

근거: [TeamRepository.java 5행](../../src/main/java/kr/ac/unilife/domain/TeamRepository.java#L5)

자기 점검: 회원 탈퇴/작업 배정의 공통 팀 행 잠금과 AI 동시 생성 제한을 비교한다.

### 9. 외부 요청과 트랜잭션 경계

학사 수집은 claim·외부 fetch·DB 반영을 나눈다. 특일 저장은 별도 HolidayCacheWriter Bean을 사용한다. 네트워크 실패를 DB 변경과 동일하게 원자적으로 제어하는 것은 아니다.

근거: [HolidayCacheWriter.java 11행](../../src/main/java/kr/ac/unilife/holiday/HolidayCacheWriter.java#L11)

자기 점검: 동일 클래스 내부 호출에서 proxy annotation이 어떻게 작동할지 일반화하지 말고 실제 외부 Bean 또는 TransactionTemplate 경로를 짚는다.

### 10. 오류·테스트·운영 증거

ErrorAdvice의 HTTP 상태와 HTML, MockMvc 메모리 DB, 공개 관측과 배포 JAR 해시의 증거 범위를 구분한다. 테스트 통과가 모든 외부 의존의 현재 성공을 뜻하지 않는다.

근거: [ErrorAdvice.java 13행](../../src/main/java/kr/ac/unilife/web/ErrorAdvice.java#L13)

자기 점검: MockMvc 테스트·실제 H2 제약·운영 E2E를 각각 무엇을 검증하는지 설명한다.

## 꼭 손으로 따라갈 네 경로

1. 회원가입: AuthController → Forms.Register → AccountService → UniversityCatalogService·UserRepository → APP_USER. 정상과 중복·형식 오류를 설명한다.
2. 개인 일정 수정: PlannerController → findByIdAndOwnerId → 소유 수업 확인 → 필드 설정 → 저장 → redirect. 소유자를 요청값으로 받지 않는 이유를 말한다.
3. 팀원 제거: writableTeam 잠금 → owner 검사 → 팀장 자기 제거 거절 → 담당 작업 null → 멤버 삭제. DB FK와 팀 소속 업무 조건의 차이를 말한다.
4. 학사 배치: 수집원 claim → 네트워크 → 결과 검증 → 해시 비교·신규/변경 기록 → 실패 상태. 배치가 학교 원문에서 사라진 행을 무조건 지우는 것으로 설명하지 않는다.

## Java 메서드 호출과 트랜잭션 경계 연습

StudyPlanService.generate가 반복해서 save를 호출하는 경우는 바깥 generate 자체에 @Transactional이 있다. 내부 save 호출에 새 프록시 트랜잭션이 매번 만들어진다고 설명하면 틀린다. HolidayService는 트랜잭션이 없는 원격 수집 후 별도 Bean인 HolidayCacheWriter.replace를 호출한다. CalendarSyncService는 TransactionTemplate로 범위를 명시한다.

[StudyPlanService.java 30행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L30) / [HolidayService.java 49행](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L49) / [CalendarSyncService.java 55행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L55)

## 데이터 보존과 삭제 설명

COURSE 삭제는 WorkItem.course를 해제하고, WORK_ITEM 삭제는 StudySession.item을 해제한다. TEAM 삭제는 활동·채팅·작업·멤버를 먼저 지운다. TEAM_TASK 삭제는 삭제 활동을 먼저 남긴다. FK RESTRICT는 삭제 순서를 대신 결정해 주지 않는다. 이 삭제 동작을 학습 목적으로 운영에서 실행하지 않는다.

## 읽기 전용 코드 이해 연습

- `ItemRepository.findByIdAndOwnerId` 메서드 이름을 조건 절로 바꾸어 말한다. 실제 운영 SQL을 실행하지 않아도 된다.
- 일반 사용자·팀원·팀장·관리자를 구분하고 `/operations`와 팀장 권한이 별개임을 찾는다.
- `@Transactional(readOnly=true)`를 발견해도 DB 계정의 강제 읽기 권한이나 악의적 코드 차단 기능이라고 답하지 않는다.
- `saveAndFlush` 다음 줄에 예외가 나면 어떤 데이터가 남을지를 트랜잭션 기준으로 설명한다.
- AI 응답 검증 실패가 WORK_ITEM을 바꿀 수 있는지 호출 그래프로 설명한다.

## 답변할 때의 순서

‘입력은 이 DTO입니다 → 현재 사용자는 Principal입니다 → 이 함수가 권한을 검사합니다 → 이 Repository 조건입니다 → 이 DB 제약이 보완합니다 → 성공은 이 응답이고 실패는 이 상태입니다 → 이 부분은 한계입니다’ 순서로 답한다.

## 혼동하지 말아야 할 말

- BCrypt는 복호화하는 저장 방식이 아니다.
- Security ROLE_USER와 TEAM.OWNER_ID 팀장 권한은 다르다.
- 알림 읽음 receipt는 모든 알림 본문의 영구 보관 테이블이 아니다.
- 연간 JSON 캐시는 완전한 관계형 정규화가 아니다.
- 비관적 잠금 일부가 전체 화면의 동시 편집을 해결하지 않는다.
- 로컬 AI 추천과 공강 자동 분할은 별도 기능이다.
- 배포가 돌아가는 사실과 다음 배치·실제 복구 성공은 별개의 증거다.

## 학습 완료 기준

[기초 20·구현 20·심화 10문항](07_EXPECTED_QNA.md)에서 답변 전 해당 파일을 직접 찾아야 한다. 줄 번호를 외우기보다 함수명·검사 조건·DB 제약을 연결한다. 실습은 코드 읽기로 진행하며 운영 계정 생성·삭제·비밀번호 재설정·메일·AI 호출을 수행하지 않는다.


## 로그인 방식 한눈에

Campus는 **이메일·비밀번호 폼 로그인 + 서버 세션 인증**을 사용한다. Spring Security의 `formLogin`이 `POST /login`을 처리하고 BCrypt로 저장 해시와 입력 비밀번호를 검증한다. 로그인한 인증 상태는 서버 세션에 저장하고 브라우저는 `JSESSIONID` 세션 ID 쿠키로 해당 세션을 식별한다. 기존 화면은 세션을 유지하며 로컬에 별도 JWT API를 추가했다(운영 적용 완료). 폼은 로그인 입력을 전송하는 방식이고, 쿠키와 세션은 인증 상태를 유지하는 방식이다. 비활성 세션 만료 기본 설정은 30분이다.

근거: `config/SecurityConfig.java:17–28`, `templates/login.mustache:7`, `application.properties:10–12`. 2026년 12월 2일 로컬 `GET /login` 응답 200과 `JSESSIONID` 쿠키 이름을 확인했다. 쿠키 값이나 사용자 비밀번호는 기록하지 않았다.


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


## Postman 네이티브 검수와 도구·라이브러리 보완 (2026-12-02)

Postman Desktop 12.39.2 Local Runner에서 실제 원본 가져오기·v3 YAML 전환·15개 요청 전체 실행을 확인했다. 테스트 30개 통과, 실패·오류·건너뜀 0개이다. 도구·인증·라이브러리와 실제 버전은 [TOOLS_AUTH_LIBRARIES.md](TOOLS_AUTH_LIBRARIES.md), 앱 실행 근거와 로컬 매니페스트 수정은 [POSTMAN_NATIVE_VERIFICATION.md](POSTMAN_NATIVE_VERIFICATION.md)를 참고한다. Gmail SMTP는 현재 535/5.7.8 인증 거부로 미해결이며, 메일 수신 성공으로 표현하지 않는다.
