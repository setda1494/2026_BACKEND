> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 팀 공통 학습과 발표 역할 안내

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 팀 구성과 기준

| 구성원 | 제공된 담당 | 이번 발표에서의 책임 |
|---|---|---|
| 최승주 20231549 조장 | 백엔드 | 인증·인가·DTO·Service·Repository·트랜잭션·DB·배포 설명 |
| 서태웅 | 프론트엔드 | Mustache·폼·CSRF 전달·fetch·달력·채팅 DOM·테마·반응형 설명 |
| 공동 | 기획·통합 테스트·발표 | 전체 요청 경로·DB 관계·구현 범위·검증 한계·질의응답 |

최종 발표일은 사용자 제공 정보 기준 2026년 12월 16일이다. 서태웅 학번은 미제공이다. 기존 TEAM_TASKS.md의 A/B 기능 분담은 과거 유지보수 제안이며 현재 제공된 담당자 정보와 동일한 것으로 단정하지 않는다. 이 문서의 발표 분담도 실제 Git 작성 이력 증명은 아니다.

## 발표 역할 분담표

| 순서 | 주제 | 주 발표자 | 상대가 이해해야 할 연결 | 실제 자료 |
|---|---|---|---|---|
| 1 | 목적·구조·현재 버전 | 공동 | HTML/JSON/SSE 구분 | 01 |
| 2 | 테이블·관계·정규화 | 최승주 | 프론트가 주고받는 id와 날짜 의미 | 03 |
| 3 | 로그인·소유권·DTO | 최승주 | username과 CSRF 필드 | 02 F01 F02 F06 |
| 4 | 폼·달력·비동기 요청 | 서태웅 | 백엔드 93일 제한·KST·end-exclusive | 06 / 02 F11 |
| 5 | 팀 권한·잠금·채팅 | 공동 | POST와 SSE, 중복 출력·권한 종료 | 02 F07 F08 F09 |
| 6 | 학사 캐시·학습·AI 구분 | 최승주 | 화면의 stale·미지원·오류 상태 | 02 F12 F13 F14 F20 |
| 7 | 검증·한계·마무리 | 공동 | 과장하지 않는 답변 | 01 / 07 |

## 공통으로 숙지할 내용

- 동일 Spring Boot 앱이 화면과 HTTP API를 제공한다.
- 인증된 사용자라는 것과 특정 데이터에 권한이 있다는 것은 다르다.
- 개인 데이터는 소유권, 팀 데이터는 소속·팀장, 운영 화면은 별도 관리자 조건이다.
- Java 입력 검증, 업무 검증, DB 제약, 브라우저 입력 제한은 서로 다른 층이다.
- 물리 FK와 논리 참조, DB DEFAULT와 Java 필드 초기값을 구분한다.
- 학사일정 지원 학교와 전국 대학 카탈로그는 다른 범위다.
- 학사·특일 캐시와 날씨 메모리 캐시의 저장 위치가 다르다.
- SSE는 수신 채널이며 브라우저 전송은 POST다.
- 규칙 기반 학습 분할과 로컬 AI 추천은 별도이며 AI는 일정을 자동 수정하지 않는다.
- JUnit·코드 분석·공개 HTTP·운영 E2E의 증거 범위를 구분한다.

## 서로에게 설명하는 연습

최승주는 서태웅에게 `findByIdAndOwnerId`와 팀 행 잠금, 종일 종료일 변환을 설명한다. 서태웅은 최승주에게 hidden CSRF가 JSON 헤더로 바뀌는 지점, AbortController·sequence, seen Set·textContent를 설명한다. 듣는 사람은 파일과 실제 조건을 다시 찾아 본다.

## 세 번의 리허설 제안

1. 구조 확인: 화면 없이 요청 경로와 18개 테이블 그룹을 말한다. 정답이 다르면 코드·스키마를 우선한다.
2. 코드 확인: 각자 3개 함수를 열어 입력·권한·DB·응답·한계를 설명한다. 상대가 Q&A에서 한 질문을 고른다.
3. 시간 확인: 12~15분 제안 대본을 읽고 정해진 수업 시간에 맞춘다. 운영 쓰기 시연 대신 코드와 저장된 다이어그램을 사용한다.

## 예상 밖 상황 대응

- 운영 접속이 안 되면 현재 실패를 말하고 구조·코드·ERD 설명으로 전환한다. 복구를 위해 서버를 임의 재시작하지 않는다.
- 외부 API나 로컬 AI가 응답하지 않으면 구현된 오류 처리와 캐시 범위를 설명한다. 미지원 학교를 지원 완료라고 바꾸어 말하지 않는다.
- 실제 계정 비밀번호·복구 코드·SMTP 값·API 키·Tunnel 토큰 화면을 열지 않는다. 자료에는 값이 없다.
- 모르는 설계 동기는 추측 대신 ‘확인되지 않았다’고 답하고 코드의 효과와 개선 가능성을 구분한다.

## 문서 간 일관성 검증

문서 생성 후 10개 파일 존재, 모든 소스 링크 경로와 줄 번호, 기능 21개별 필수 항목, Q&A 20+20+10, API method/path 74개, DB 명세 18개·컬럼 134개, ERD의 20 물리 FK와 4 논리 관계, 민감 형태, 원본 소스 해시를 검사한다. 결과는 아래 검증 기록과 assets/검증_결과.json에 남긴다.


### 최종 검증 기록 — 2026년 12월 1일

[검증 결과 JSON](assets/검증_결과.json)에 기록한 27개 항목을 통과했다.

| 검사 | 확인 결과 |
|---|---|
| 산출물 | 요청한 Markdown 10개 생성 |
| 기능 해설 | 21개 기능에 목적·함수·원문·실행 순서·입출력·DB·효과·한계·구어체 설명 포함 |
| 코드 근거 | 소스 인용 354곳의 실제 줄 원문 대조, 핵심 코드 블록 21개 원문 일치 |
| 예상 질문 | 기초 20개·구현 20개·심화 10개, 모두 실제 근거 포함 |
| API | 코드 목록과 문서 method/path 74개 일치 |
| DB | 18개 테이블·134개 컬럼 명세, 기존 분석과 새 스냅샷의 제약·키·인덱스 전체 일치 |
| ERD | 물리 FK 20개 연결 대조, 논리 관계 4개 분리, 전체·기능별 SVG/PNG 각각 6개 파일 정상 |
| 문서 | 상대 링크·줄 번호·코드 블록 짝·임시 문구 검사 통과 |
| 민감정보 | 명백한 개인키·API 토큰·JWT 형태 검출 없음. 비밀 설정·운영 데이터 행은 복사하지 않음 |
| 원본 보존 | 소스·스크립트 248개 시작 시점 해시와 일치. 기존 PID 68050 생존 확인 |

ERD 전체 PNG는 3380×3050이다. 많은 연결이 겹치는 전체 개요와 함께 기능별 상세 ERD를 사용한다. Mermaid 원문은 Markdown에 포함했으며 모든 블록을 Mermaid 엔진으로 렌더링한 검사는 수행하지 않았다. ERD SVG 구문과 PNG 파일 읽기는 별도로 검사했다.

이 검증은 자료의 구조·출처·일관성과 원본 보존 검사다. 이번 작업에서 애플리케이션 테스트, 운영 CRUD, 외부 API·메일·AI·SSE 종단 간 실행을 새로 수행한 결과가 아니다. DB 파일 복사본의 트랜잭션 일관성 보장도 별개다.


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
