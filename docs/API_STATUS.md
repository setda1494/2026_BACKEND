# 2026-11-14 공개 반영 검증

새 학습·개인화·협업·학사 변경 화면 및 캘린더 확장을 공개 도메인에 반영. 학습/팀/설정 실제 저장, FullCalendar, 공식 공휴일 표시 검증. KASI 2026년 103개/2027년 137개 시작 수집 성공. 관리자 화면은 계정 ID 설정 전 차단 유지. [배포 상세](DEPLOYMENT_20261114.md).

# 2026-11-13 로컬 고도화 추가

외부 API 추가 없음. 기존 통합 캘린더에 소유자 학습 세션(`filter=study`) 연결. 신규 인증 화면/POST 및 알림 필터는 [ENHANCEMENT_RESULTS.md](ENHANCEMENT_RESULTS.md)에 정리. 관리자 권한은 APP_OPERATIONS_ADMIN_IDS 기본 차단. 로컬 검증 완료, 공개 환경 미반영.

# API 및 외부 서비스 상태 — 2026-11-10

최신 후속 기능: 인증된 GET /source HTML 소스 보기 공개 반영. 빌드 시 허용된203개 코드 파일만 snapshot으로 묶으며 실제 키/DB/로그/실행 중 파일 시스템은 제공하지 않는다. 새 외부 API·라이브러리 없이 기존 MVC/테마 재사용. Java140개·실제 비밀값 비포함·공개4조합·경로 이탈404 및 최신 공개 새로고침24회 로그인 유지 확인. 세부 범위/한계는 SOURCE_VIEWER.md.

최신 공개 검증: 전용 일반 계정으로 실제 로그인한 공개 HTTPS에서16개 달력 조합·공식 특일정보103/137·대체공휴일 상세·학교 일정을 확인했다. favicon 로그인 세션 경쟁조건을 최소 수정해133개 회귀 및 공개 자연 로그인/이동을 재확인했다. 배치는 동일 배포 클래스의 실제 cron 발화→공식 수집→저장을 분리 메모리DB에서 통과했고 현재 운영 스케줄러도 활성이다. 운영 시계는 변경하지 않았으며 다음2026-11-11 04:00/04:15 KST 정시 실행은 관찰 전이다. 최신 근거: [공개 로그인·배치 검증](PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md).

VERIFIED는 실제 응답/작동 확인, IMPLEMENTED는 구현·테스트만 확인, MOCK은 예시, PLANNED는 미구현, BLOCKED는 인증/외부 조건, UNUSED는 미사용이다. 테스트 fixture 성공을 실제 연결 성공으로 표시하지 않는다. 사용자 승인 후2026-11-10 08:07 KST 신규 통합을 공개 반영했다. 기존4교 연동도 유지한다.

## 기존 외부 연결

|대상|상태|이번 확인 및 근거|
|---|---|---|
|동양미래대 HTML POST|VERIFIED|공개 학교149 ACTIVE, OfficialCalendarProvider|
|연세대 신촌 HTML POST|VERIFIED|공개259 ACTIVE, 미래258은 미지원|
|서울대 관악 HTML GET|VERIFIED|공개199 ACTIVE, SnuCalendarProvider|
|고려대 서울 학사팀 HTML GET|VERIFIED|공개58 ACTIVE, 세종59는 미지원|
|Open-Meteo REST|VERIFIED|실제 현재기온 및7일 응답. 기상청 직접 API 아님|
|Gmail SMTP|VERIFIED|기존 사용자 메일 수신 확인 이력, 이번에는 설정 존재/사용0600 확인만 수행. 추가 발송 없음|
|Cloudflare Tunnel|VERIFIED|실제 공개 HTTPS 학교 검색/로그인 응답. 관리 REST API 사용 아님|
|로컬 Ollama qwen3:8b|VERIFIED|이전 실제 생성 검증 이력. 이번에는 loopback 버전 응답만 확인, 재생성 없음|

증거: output/api-integration/audit-facts.json, 기존 PUBLIC_DEPLOYMENT_2026_11_10.md, SNU_KOREA_VERIFICATION.md. 서버 부팅 스케줄 설정과 실제04:00/04:15 도달 실행은 구분한다.

## 신규 통합

|대상|상태|조건/한계|
|---|---|---|
|전국 대학 공식 표준데이터 다운로드|VERIFIED|공식 JSON 실제1,995행 중 대학262/전문대학180,442캠퍼스. DB 캐시 검색, 키 불필요. 실시간 GW API와 구분|
|지역·유형 필터 및 가입/프로필 학교 저장|VERIFIED|기존 ID/FK 유지. 지역17개, 유형 UNIV/COLLEGE, 검색최대30|
|FullCalendar Standard6.1.20|VERIFIED|MIT 무료 로컬 번들, 한국어·월/주/일/목록·상세·기존 폼 추가/수정|
|Luxon3.7.2 + 무료 Luxon3 plugin6.1.20|VERIFIED|Asia/Seoul 변환. 신규 외부 JS3개 제품/한국어 locale 제공, CDN 런타임 없음|
|KASI 공식3종 조회 client/연간 DB 캐시|VERIFIED|실제 인증 응답으로2026년103건/2027년137건 수집·DB조회·달력 확인. 로컬 검증 후 공개 서버 초기 수집도 확인|
|KASI 실제 공휴일·대체공휴일·국경일·기념일 수집|VERIFIED|발급된 키를 비공개 파일에서 환경변수로 전달, Mock OFF. 대체공휴일 포함 실제 수집 성공|
|특일정보 예시 모드|MOCK|HOLIDAYS_MOCK_ENABLED=true에서만 표시. KASI/MOCK 캐시 분리, 예시 표시. 완전한 연간 공휴일 목록 아님|

인증키 없이도 앱은 실행된다. 키 없는 기본 모드에서는 공식 공휴일을 제공한다고 표시하지 않는다. 초기 preview는 Mock을 사용했고, 후속 키 입력 후에는 실제 KASI 모드로 전환했다. 이후 사용자 승인으로 공개 서버에도 반영했다. 현재 검증 결과는 아래 완료 기록을 따른다.

## 자체 API와 접근 권한

|방식/경로|상태|권한/의미|
|---|---|---|
|GET /api/universities?q=&region=&type=|VERIFIED|공개 JSON, 기존검색 확장. type=UNIV/COLLEGE|
|GET /api/calendar/events?start=&end=&filter=|VERIFIED|세션 로그인, start포함/end제외, 최대93일. Principal 기준 본인개인/본인학교/현재소속팀만 제공. no-store|
|GET/POST /teams/{id}/messages|VERIFIED|기존 채팅 JSON, 팀원만. POST CSRF|
|GET /teams/{id}/events|VERIFIED|기존 채팅 SSE, 팀원만|
|GET /notifications/feed|VERIFIED|본인 알림 JSON|

기존 VERIFIED 내부 API는 선행 기능 테스트/브라우저 검증 이력이 있고 이번에는 전체 회귀로 확인한다. 별도 신규 실서비스 계정을 만들어 운영에 쓰기 검증하지 않는다. HTML/폼 화면은 REST JSON과 구분한다. 일정 쓰기는 기존 /items, /courses, /teams 소유권·CSRF 검증을 재사용한다. 공식학교/특일정보는 읽기 전용이며 사용자가 원천을 편집하는 API는 없다.

## 설정·미연결·계획·의존성

|항목|상태|설정/설명|
|---|---|---|
|SMTP_* 및 RECOVERY_MAIL_ENABLED|VERIFIED|비공개 mail.json에 필요한 값 존재/활성,0600. 값 비공개|
|Cloudflare Tunnel 파일|VERIFIED|내용 존재0600, 관리 API 토큰과 다름|
|KASI_SERVICE_KEY|VERIFIED|프로젝트 비공개 파일0600 저장·환경변수 로드. 실제 키 값은 출력하지 않음|
|HOLIDAYS_MOCK_ENABLED|IMPLEMENTED|기본false, 예시만 별도 허용|
|HOLIDAYS_SYNC_ENABLED / HOLIDAYS_SYNC_ON_STARTUP|IMPLEMENTED|기본true/false.04:15 KST 현재+다음연도. 키 없으면 호출 안 함|
|APP_UNIVERSITY_REFRESH_ON_STARTUP|IMPLEMENTED|기본false, 운영자 명시적 시작 시 공식 데이터 한 번 수집. 검색마다 외부 요청 없음|
|대학정보 GW REST/별도 serviceKey|UNUSED|공식 메타데이터만 조사. 실제 클라이언트는 표준데이터 다운로드를 사용|
|학사 REST/ICS/공식 파일 Provider|PLANNED|인터페이스 확장 지점, 구현 공급자 없음|
|Google OAuth/Google Calendar/Gmail REST/기상청 직접 API/클라우드 AI|UNUSED|현재 연결 없음. 코드 없는 항목을 확정 계획으로 표시하지 않음|
|Java 의존성|VERIFIED|web/mustache/JPA/security/validation/mail/H2 실제 코드 사용. 불필요한 새 Java 의존성 없음|
|빌드 다운로드|VERIFIED|Maven Central/Gradle/Azul은 빌드·도구용, 사용자 기능 API 아님|

FullCalendar는 외부 데이터 API가 아닌 JS UI 라이브러리다. 기존 자체7개 JS에 버전 고정 vendor 파일이 추가된다. FullCalendar/locale/Luxon/plugin은 기존 배경/반투명 CSS 변수 위에 적용한다. 요청별 style nonce로 동적 스타일만 허용하며 unsafe-inline/eval을 추가하지 않는다.

## 공식 문서·조건

- 대학 표준데이터: https://www.data.go.kr/data/15107736/standard.do — 공식 JSON-LD 무료/제공기관/이용허락범위 정책 URL 확인. 다운로드 요청/정확한 검증 범위는 UNIVERSITY_DATA_INTEGRATION.md.
- 특일정보: https://www.data.go.kr/data/15012690/openapi.do — 무료, 이용허락 제한 없음. 고정 endpoint/요청·응답은 KASI_INTEGRATION.md. 문서 및3개 operation 메타데이터 확인과 키 포함 실제 데이터 응답은 별개다.
- FullCalendar Standard MIT: https://fullcalendar.io/license — Premium 미사용. 고정 배포본·라이선스/해시는 static/js/vendor에 보관.
- Open-Meteo: 기존 WEATHER.md의 비상업용 무료 범위/제한을 유지한다.

## 미완료 및 오류

실제 KASI 응답·임시/대체공휴일 최신성, 다음 스케줄 실행·장기 운영, 실제 사용자 로그인/메일 추가 발송, 화면읽기 프로그램 수동 검증은 미완료다. 기존 오래된 로그인 폼 오류 화면의 errorCode 모델 누락은 선행 작업에서 알려졌고 이번 API 변경에 포함하지 않았다. 대학 원천 전체 행수가 바뀌면 현재 보수적 완전성 검사가 갱신을 거부하므로 공식 원천/기대 행수 재검토가 필요하다.

최종 로컬 실행·브라우저·테스트 결과와 공개 미배포 경계는 [API_INTEGRATION_VERIFICATION.md](API_INTEGRATION_VERIFICATION.md)를 따른다. 신규 VERIFIED 항목은 로컬 검증이며 공개 서버 반영을 의미하지 않는다.


## 후속 실제 특일정보 연결 — 최신

키 입력 완료 후 실제 인증된3개 분류 수집/DB캐시/달력을 검증했다.2026년103건(휴일표시22건),2027년137건(휴일표시24건), 각 연도의 대체공휴일 포함. 이 수는 공휴일뿐 아니라 국경일·기념일을 합친 중복제거 항목 수다. Mock OFF·모든 응답mock=false·고유ID·공식출처 및2026-03-02 대체공휴일 상세를 확인했다. 정상 콘솔/서버 오류 없음, 키 로그 노출 없음. 공개 서버는 기존 release다. 초기 BLOCKED/MOCK 및 실제 연결 미완료 기록은 이 후속 결과로 갱신한다. 상세와 미검증 범위는 KASI_LIVE_VERIFICATION.md.


## FullCalendar·특일정보 공개 반영 — 최신

사용자가 공개 도메인 반영을 명시적으로 승인하여2026-11-10 08:07 KST 배포했다. 기존 public/운영 DB/SMTP/Tunnel·KASI 비공개 설정을 유지하고 이전 JAR·종료 상태 DB를0600백업했다. 공개 서버의 실제 KASI 초기 수집 로그에서2026년103건/2027년137건 저장 성공, 기존4교 ACTIVE 확인. 공개 FullCalendar/locale/Luxon/plugin/JS/CSS는 현재 release와 바이트 일치 HTTP200, 공개 학교 필터/모바일/다크reload·익명 캘린더/JSON 로그인 이동 확인. 실제 사용자 계정 로그인/메일 재발송·차기04:15 배치 관찰은 미수행. 이전 공개 미배포 기록은 당시 상태이며 최신은 PUBLIC_FULLCALENDAR_DEPLOYMENT_2026_11_10.md를 따른다.
