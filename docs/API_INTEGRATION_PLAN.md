# 외부 API 통합 개발 계획 — 2026-11-10

## 목표와 선택

사용자 지시서의 Phase0~5를 기존 Spring MVC/JPA/Mustache 구조에 점진적으로 적용한다. 기존 공개 서버와 운영 DB는 교체하지 않는다. 전체 재작성·유료 API·Premium·Git push·시스템 설정 변경은 제외한다. 명시적 즉시 구현 요청에 따라 추가 설계 승인 대기 없이 진행한다.

대학정보는 이미 검증한 공공데이터포털 전국대학및전문대학정보표준데이터의 실제442캠퍼스 snapshot을 재사용한다. 인증키를 요구하는 GW API와 구분하며, 샘플로 격하하거나 실시간 API로 과장하지 않는다. DB 검색에 지역·대학/전문대학 필터와 원천 학교 유형을 추가한다. 검색당 외부 호출은 없다. 기존 회원가입/프로필 FK와 학사 Provider 키를 보존한다.

FullCalendar Standard6.1.20을 버전 고정해 로컬 제공한다. Luxon3.7.2 및 무료 timezone plugin6.1.20으로 Asia/Seoul을 브라우저 시간대와 분리한다. CDN 런타임 의존·빌드 도구 추가·Premium 없이 월/주/일/모바일 목록을 제공한다. 기존 CSS 변수/반투명 패널/배경을 유지한다. 새 통합 JSON endpoint만 추가하고 쓰기는 기존 소유권 검증 폼을 재사용한다. 드래그 저장을 가장하지 않는다.

한국천문연구원 특일정보는 서버측 고정 HTTPS endpoint에 serviceKey로 조회한다. 공휴일/국경일/기념일을 연도별 공통 DB 캐시로 저장하고 날짜+이름 중복을 통합한다. 모든 페이지/분류 수집 및 검증 성공 후 원자 반영, 실패 시 이전 정상 데이터 보존. 키가 없으면 기본 실행을 유지하며 별도 mock 설정에서만 예시를 표시한다. Mock은 실제 공휴일로 표시하지 않는다.

## Phase0 기존 현황

|항목|시작 시 상태|근거|
|---|---|---|
|동양미래/연세신촌/서울대관악/고려서울 HTML Provider|VERIFIED 공개4교 ACTIVE 확인 이력, 작업 시 재확인|calendar 패키지, 이전 배포 검증|
|Open-Meteo 현재/7일 날씨|VERIFIED 실제 응답 확인 이력|WeatherClient|
|Gmail SMTP/Cloudflare Tunnel|VERIFIED 사용자 메일 확인 및 공개 HTTP 응답|RecoveryMailer, 전용 실행기|
|Ollama qwen3:8b|VERIFIED 이전 실제 추론, 이번 생성 재검증은 별도|OllamaClient, 검증 문서|
|대학 목록|VERIFIED 실제 공식 데이터 다운로드/DB442, GW REST는 UNUSED|UniversityCatalogService, catalog provenance|
|자체 JSON|학교 검색/채팅 GET+POST/알림 GET, 채팅 SSE|web controllers|
|외부 JS|시작 시 없음|static/js, templates|
|REST/ICS 학사 공급자|PLANNED 확장 지점, 실제 공급자 없음|UniversityCalendarProvider 문서|
|DataGo GW 서비스|UNUSED 조사만 있음, 클라이언트/키 없음|UNIVERSITY_SOURCES|

상태 정의: VERIFIED 실제 연결 검증, IMPLEMENTED 코드만 검증, MOCK 예시/fixture, PLANNED 미구현, BLOCKED 키/외부 조건, UNUSED 미사용. 현재 확인 증거와 과거 확인을 API_STATUS에서 구분한다. 비밀 값은 기록하지 않는다.

## 실행 작업과 책임

- [x] Phase0: 실제 공개 상태/설정 존재 여부/의존성을 재조사하고 API_STATUS 작성. 공식 문서 URL·이용 조건·연결 한계 기록.
- [x] Phase1: University/Repository/CatalogService/search DTO/학교 선택 partial·JS 확장. 고정 공식 데이터셋을 서버에서 가져오는 제한된 갱신 경로와 실패 보존, 유형·지역·캠퍼스 검증. 기존 ID/FK 보존 테스트.
- [x] Phase2: IntegratedCalendarService의 집계 재사용, GET /api/calendar/events(start,end,filter) 인증·기간 제한·사용자/팀 범위. 고유 id, 종일 exclusive end, 시간 일정+09:00. FullCalendar/모바일/상세 dialog/기존 추가·수정 폼 연결.
- [x] Phase3: holiday 패키지의 client/cache/service/lifecycle/테스트. 인터페이스 HolidayService.events(LocalDate from, LocalDate to) -> List<HolidayView>, HolidayService.status() -> 상태/안내. HolidayView는 key/title/date/isHoliday/kinds/mock을 제공한다. 원격 키 없음은 BLOCKED, 명시적 mock profile은 MOCK. 연도별 제한·오류 보존 테스트.
- [x] Phase4: 기존4교 Provider/학교 변경/미지원 fallback 유지. 학교 정보 API와 학사일정 분리 확인.
- [x] Phase5: Gradle preview 전용 빌드/Java·JS·Python 회귀, 격리 DB/브라우저 PC1440×900·모바일390×844·양테마, 권한·중복·시간대·외부 실패 검사. API_STATUS/HANDOFF 갱신.

독립된 대학 목록과 특일정보 구현은 파일 소유권을 나눠 병렬 작업하고, 통합 API/UI는 주 작업자가 담당한다. 공유 Gradle 빌드는 순차로 수행한다. 운영 데이터·회사 프로젝트는 접근/변경하지 않는다. 각 구현자는 테스트를 먼저 만들고 독립 검토 후 통합 검증한다.

## 인터페이스와 위험 검증

FullCalendar API는 인증 Principal만 사용한다. userId/teamId 임의 조회 파라미터를 받지 않는다. 학교/공휴일은 읽기 전용이고 개인/과제/시험/수업/팀 편집은 기존 권한 처리 URL로 연결한다. 전 범주에 안정적 prefix ID를 사용한다. 종일 종료일은 기존 inclusive 값을1일 더한 exclusive 날짜다. 종료 시각 없는 마감은 start만 제공하고 가짜 지속시간을 저장하지 않는다. 조회 기간은 최대93일,1900~2100 범위이며 네트워크 수집을 사용자 조회에 묶지 않는다.

중점 테스트: 타인 개인/탈퇴 팀 일정 누출, 이름이 같아도 다른 일정 보존, 연말·자정·브라우저 다른 timezone, 월 경계 기간 일정, 잘못된 JSON/XML/부분 페이지/초과 응답/타임아웃, 키 없는 시작, 실패 시 캐시/기존 FK 유지, HTML 문구의 안전한 textContent 렌더링. 자동 테스트와 실제 외부 연결 결과는 별도로 보고한다.

## 난이도와 설정

대학 필터는 낮음, 고정 데이터 갱신은 중간, FullCalendar/권한·시간대 집계는 중간, 특일정보 원자 캐시/오류 처리는 중간이다. 추가 유료 계정/Java 의존성은 필요 없다. 특일정보 실제 연결에는 공공데이터포털 무료 활용신청 및 환경변수 KASI_SERVICE_KEY가 필요하다. 키는 채팅·Git·브라우저로 전달하지 않는다.


## 완료 상태

Phase0~5의 코드 구현/로컬 검증을 완료했다. 실제 특일정보 API는 키가 없어 BLOCKED이며 Mock 테스트/미리보기로 구분했다. 신규 공개 배포는 승인 범위가 아니므로 미수행. 정확한 결과와 남은 설정은 API_STATUS.md 및 API_INTEGRATION_VERIFICATION.md를 따른다.


후속 갱신: 사용자 키 입력 후 실제 KASI 인증 수집도 VERIFIED로 전환했다.2026년103건/2027년137건 캐시 및 실제 달력을 확인했다. 이전 키 없음 BLOCKED 기록은 당시 상태이며 최신은 KASI_LIVE_VERIFICATION.md를 따른다. 공개 미배포 경계는 유지한다.


## FullCalendar·실제 특일정보 공개 배포 완료 — 2026-11-10 08:07 KST

사용자 명시적 승인으로 새 통합을 공개 반영했다. Java132/Node12/Python6 통과 후 이전 JAR/정상 종료 운영 H2를0600백업하고 동일 DB·public/SMTP·KASI 환경으로 불변 JAR를 실행했다. 실제 공개 서버의 공식 KASI 캐시2026년103건/2027년137건 저장 로그, 기존4교 ACTIVE, 공개 JS/CSS/무료 vendor=release 바이트 일치, 공개 필터/모바일/다크reload·익명 로그인 보호 확인. 운영 테스트 계정 생성/실사용자 로그인/메일 추가 발송은 하지 않았다.04:00 학사/04:15 특일정보 Asia/Seoul 배치 설정이며 차기 도달 실행은 미관찰.

release18d38d8d2437897e770e03fcfcac71ca9bf6209fe124e8c10db305d3c4fb4de4, 증거/백업 output/deployments/20261110-080711-fullcalendar-holidays 및 latest-path.txt. 키값을 로그/문서에 기록하지 않았다. 현재 공개 반영 상태/한계는 PUBLIC_FULLCALENDAR_DEPLOYMENT_2026_11_10.md가 최신 기준이다. 다음은 실사용자 달력 확인·첫 배치 관찰·실패/복원 검수이며 기존 오류 화면 errorCode 항목은 별도다.
