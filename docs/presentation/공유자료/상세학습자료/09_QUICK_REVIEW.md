> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 발표 직전 빠른 복습

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 60초 구조 설명

브라우저 → Cloudflare Tunnel → 내장 Tomcat → Security → MVC Controller → Service → Repository/JPA → H2 → Model/HTML 또는 JSON/SSE. 별도 React 앱·JWT·WebSocket 프로젝트가 아니다.

## 숫자와 버전

- Java 21 / Spring Boot 3.5.16 / Gradle 8.14.3 / H2 2.3.232.
- 실제 운영 Java 파일 97개 / Java 테스트 파일 32개.
- 애플리케이션 테이블 18 / 컬럼 134 / PK 18 / FK 20 / UNIQUE 10 / 인덱스 55 / 명시 CHECK 0.
- 명시 MVC 경로 72 + Security 로그인·로그아웃 2 = HTTP 조합 74. JSON API만 74개가 아니다.
- PK 자동 증가 16개. HOLIDAY_YEAR_CACHE와 USER_PREFERENCES의 PK는 다르다.

## 반드시 구분할 열 가지

| 혼동하기 쉬운 말 | 실제 구현 |
|---|---|
| 로그인 POST Controller | SecurityConfig formLogin 필터 |
| 과제와 시험이 각각 다른 테이블 | WORK_ITEM의 Kind enum |
| 작업 담당자 FK가 팀 소속까지 검사 | FK는 사용자 존재, Service가 현재 팀원 검사 |
| 모든 ID 컬럼이 FK | 개인화·변경 이력·활동 작업 ID는 일부 논리 관계 |
| @Transactional이 외부 요청도 모두 원자화 | DB 작업 범위이며 외부 메일·HTTP는 별도 |
| saveAndFlush가 즉시 커밋 | DB 동기화이며 외부 트랜잭션 롤백 가능 |
| 채팅은 WebSocket | POST JSON + DB 폴링 후 SSE |
| 자동 학습 분할은 AI | 공강 후보를 탐색하는 규칙 기반 |
| 다크 모드도 DB 개인화 | 테마는 localStorage, 위젯·알림은 DB |
| 코드가 있으면 운영 성공도 확인 | 구현과 현재 E2E·외부 의존 성공은 별개 |

## 5개 코드 위치를 즉시 찾기

- [SecurityConfig.java 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26)
- [PlannerService.java 24행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L24)
- [TeamMember.java 7행](../../src/main/java/kr/ac/unilife/domain/TeamMember.java#L7)
- [calendar.js 49행](../../src/main/resources/static/js/calendar.js#L49)
- [ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44)

## 질문을 받으면 답하는 틀

1. 어떤 요청과 입력인가.
2. 현재 사용자와 권한 조건은 어디인가.
3. 어떤 Service·Repository 조건과 DB 제약인가.
4. 트랜잭션 및 성공·실패 응답은 무엇인가.
5. 실제 한계는 무엇인가.

## 발표 직전 확인

[Q&A 50문항](07_EXPECTED_QNA.md) 중 B03·B05·B11·B15, C01·C03·C07·C11·C14·C15, A01·A02·A05·A10을 서로 무작위로 질문한다. 실제 파일을 열어 한 문장씩 답한다. 운영에 임시 데이터를 만들거나 공개 비밀번호를 보여 줄 필요는 없다.

[전체 함수 해설](02_SOURCE_CODE_GUIDE.md) · [ERD](03_DATABASE_DESIGN.md) · [API](04_API_SPECIFICATION.md) · [발표 대본](08_PRESENTATION_SCRIPT.md)


## 로그인 방식 한눈에

Campus는 **이메일·비밀번호 폼 로그인 + 서버 세션 인증**을 사용한다. Spring Security의 `formLogin`이 `POST /login`을 처리하고 BCrypt로 저장 해시와 입력 비밀번호를 검증한다. 로그인한 인증 상태는 서버 세션에 저장하고 브라우저는 `JSESSIONID` 세션 ID 쿠키로 해당 세션을 식별한다. 기존 화면은 세션을 유지하며 로컬에 별도 JWT API를 추가했다(운영 적용 완료). 폼은 로그인 입력을 전송하는 방식이고, 쿠키와 세션은 인증 상태를 유지하는 방식이다. 비활성 세션 만료 기본 설정은 30분이다.

근거: `config/SecurityConfig.java:17–28`, `templates/login.mustache:7`, `application.properties:10–12`. 2026년 12월 2일 로컬 `GET /login` 응답 200과 `JSESSIONID` 쿠키 이름을 확인했다. 쿠키 값이나 사용자 비밀번호는 기록하지 않았다.


## 인증·계층 발표 직전 확인

- 현재 방식: 폼 로그인 + 서버 세션 + JSESSIONID, 기존 화면은 JWT 미사용, 로컬 API는 JWT 추가.
- 선택 이유: 같은 서버의 화면·API와 Security 기본 흐름에 적합하다는 해석. 당시 동기는 미확인.
- 세션 단점: 상태 저장과 다중 서버의 공유·장애 정책. JWT 단점: 만료·폐기·갱신·키·보관 정책.
- 쿠키는 운반 수단, JWT는 토큰 형식. JWT도 쿠키에 담을 수 있다.
- 세션은 무조건 DB 조회가 없는 방식이 아니다. Campus validSession은 DB를 조회한다.
- PPT 23장 비교, 24~25장 인증 질문, 26장 3레이어. 상세 Q&A 총 60개.
- 대시보드 조회는 TeamService로 이동했다. 로컬 수정, 운영 적용 완료.
- 3레이어는 Controller / Service / Repository의 논리적 책임 구분이다.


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
