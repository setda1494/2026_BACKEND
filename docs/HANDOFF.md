# 최신 — 2026-11-14 공개 배포 완료

사용자 승인으로 8개 고도화 영역을 https://campus.setda1494.dev 에 배포했다. 기존 운영 DB/비공개 설정 보존, 오프라인 백업 및 별도 경로 복구 조회 성공. 공개 일반 QA 로그인·저장·40화면·새로고침 15회 확인, 오류 0, 임시 데이터 정리 완료. PID 67998 / release SHA `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 운영 관리자 ID 미지정 기본 차단 유지. [배포 상세](DEPLOYMENT_20261114.md).

---

# 최신 인계 — 2026-11-13 통합 고도화

브리핑·시간표/공강·학습계획·알림센터·팀 칸반/댓글·개인화·학사 변경 추적·관리자 운영 상태를 로컬 구현. Java 151/Python 2 성공, 브라우저 40화면 확인. **공개 도메인 미배포**. 운영 DB 보존. 세부 내용은 [ENHANCEMENT_RESULTS.md](ENHANCEMENT_RESULTS.md), 관리자/백업 절차는 [OPERATIONS.md](OPERATIONS.md). 다음 작업은 승인된 공개 반영 및 실제 학사 변경 확인.

---

> 최신 운영 상태(2026-11-10): 공개 FullCalendar·공식 공휴일 및4교 연동 정상, 전용 일반 계정 실제 로그인·16조합 검증 완료.
> 이후 사용자 요청으로 ‘함께 쓰는 도구 → 사이트 코드’203개 파일 읽기 기능도 공개 반영했다. Java140개 통과·실제 비밀값 비포함 확인, 공개 반영 후 새로고침24회 로그인 풀림0. 최신 기능/범위는 SOURCE_VIEWER.md.
> 현재 release80384e0512d8736413b20ba7f648ea3f704f1c192a2e08c10a8f13bbb8908216. DB/public/SMTP/Tunnel/KASI·배치 설정 유지. 이전 JAR/종료 상태 DB0600백업은 최신 deployment.json 참조.
> 실제 Spring cron 발화·공식 수집·저장은 별도 메모리 DB에서 검증했다. 운영/OS 시계는 변경하지 않았다. 다음 운영 실행은2026-11-11 04:00/04:15 KST로 정시 관찰은 남음.
> 최신 근거·남은 범위: [PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md](PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md). 전용 계정 비밀은 .runtime/public-calendar-qa.json의0600파일에만 보관한다.
> 기존 사용자는 로그인 → 설정 → 학교 선택/저장. 아래 “배포 승인 대기/로컬만”은 이전 개발 이력이다.

> 최신 개발 상태(2026-11-09): 전국 대학 선택·공식 학사일정·날씨를 구현/검증했다.
> 새 기능은 localhost:18371의 별도 DB에 있고 공개 도메인은 직전 글래스 UI release다.
> 새 기능의 공개 반영은 별도 승인 대기다. 이전 “공개 배포 완료”는 글래스 UI만 가리킨다.

> 최신 운영 상태: 2026-11-08 사용자 승인으로 Campus Glass 배경/UI 공개 배포 완료.
> https://campus.setda1494.dev — 공개 페이지/자산/라이트·다크 렌더링 검증.
> 아래 과거 단계의 “승인 대기/배포 전” 기록은 이 상태로 대체한다.

# 인수인계 — 2026-11-08 최신

## 위치와 보호 범위

프로젝트는 `/Users/a1/Projects/university-life-platform`, 브랜치는 `codex/university-mvp`다.
새 저장소로 전체 소스가 untracked이며 커밋·원격 push·PR은 없다. SETDA와 다른 프로젝트/DB는 변경하지 않았다.
인증·수업·과제·시험·일정·할 일·팀·채팅·알림·로컬 AI·무료 계정 복구가 구현되어 있다.
[REQUIREMENTS.md](REQUIREMENTS.md), [API.md](API.md), [ARCHITECTURE.md](ARCHITECTURE.md)를 참고한다.

## 공개 서버와 로컬 미리보기 구분

- 공개: https://campus.setda1494.dev → 기존 Cloudflare Tunnel → loopback 8080.
- 사용자가 외부 PC 접속·Gmail 메일 수신·로그인을 확인했다. Gmail/Tunnel 설정은 준비 상태가 아니라 사용 중이다.
- 2026-11-08 사용자 승인 후 배경·글래스 UI를 공개 서버에 반영했다. 로그인/CSS/두 배경 HTTP 200 및 소스 바이트 일치를 확인했다.
- 로컬 새 UI: http://localhost:18371, 별도 `demo` 프로필/`data/ui-glass-preview` H2. SMTP 발송 비활성화.
- 공개 H2는 `data/unilife`. 설정/토큰은 `.runtime/` 안에만 있고 문서/Git에 포함하지 않는다.
- 공개 PID 기록 `output/local-server.pid`, 미리보기 `output/ui-glass/preview.pid`. PID는 재시작 때 바뀌므로 기록/프로세스를 확인한다.
- cloudflared·DNS·Gmail·자동 시작 서비스·Mac 절전 설정은 이번 UI 작업에서 변경하지 않았다.
- 미리보기는 사용자의 검토를 위해 실행 유지했다. 브라우저 QA 세션만 종료한다.

## UI 구현과 검증

[UI_DESIGN_SYSTEM.md](UI_DESIGN_SYSTEM.md), [UI_VERIFICATION.md](UI_VERIFICATION.md)가 최신 기준이다.
라이트 기본/저장형 다크, 6개 메뉴, 모바일 접이식 메뉴, Bento 대시보드, 파스텔 시간표,
체크형 할 일/필터, 인증·복구·설정 및 기존 팀/채팅/알림/추천 화면의 공통 스타일을 구현했다.
Java Controller 변경은 표시 데이터와 제목에 한정하고, 서비스/도메인/설정/빌드 설정 중 45개는 사전 UI 백업과 동일하다. SecurityConfig는 배경 자산 두 URL의 공개 허용만 추가했다.
최신 Java 58 + Node 12 + Python 4 테스트 통과. UI 검증 상세와 한계는 별도 문서에 기록했다.
이전 기능의 검증은 VERIFICATION.md, LATE_FEATURES_VERIFICATION.md, ACCOUNT_RECOVERY_VERIFICATION.md 참조.

## 실행 중 archive 보호

초기 일반 bootJar가 실행 중 JAR를 덮어써 공개 서버의 정적 리소스/로그인 오류가 발생했다.
UI 이전 소스 백업으로 release를 복구하고 같은 공개 설정/DB로 재시작했다.
종료 상태 DB 백업 `output/backups/unilife-ui-restore-20261108.mv.db`는 0600 권한이다.
`scripts/run-configured.py`는 이제 JAR SHA256별 `.runtime/server-<hash>.jar`를 복사/검증해 실행한다.
후속 빌드가 실행 archive에 영향을 주지 않는 Python 회귀 테스트를 추가했다.
복구 후 HTTPS 로그인·CSS HTTP 200 및 공개 CSS=UI 이전 CSS 바이트 일치를 확인했다.

UI 개발 중에는 기존 release `build/libs/university-life-platform-0.1.0.jar`를 교체하지 않는다.
현재 preview init script는 Git 제외 `output/ui-glass/preview.init.gradle`에 있다.

```sh
./scripts/gradle.sh --init-script output/ui-glass/preview.init.gradle test bootJar
node --test src/test/js/*.test.cjs
python3 -m unittest discover -s src/test/python -v
```

이 빌드는 `university-life-platform-ui-preview.jar`를 생성한다. 사용자 승인 전 공개 서버를 이 JAR로 재시작하지 않는다.
일반 bootJar/clean은 release 파일을 교체/삭제할 수 있으므로 공개 반영 승인 전에는 사용하지 않는다.
이후 배포 승인 시 별도 백업·선택한 archive·복구 경로·공개 스모크를 확인한다.

## 미완료와 다음 우선순위

1. 사용자 UI 검토와 명시적 공개 반영 승인 후 배포/공개 회귀 확인.
2. VoiceOver·Safari·실제 휴대폰 검수, Mac 재시작 후 서버/터널 운영 방식 결정.
3. 학기·반복 예외, 팀장 위임, 목록 검색/페이지네이션, MySQL/Flyway를 별도 범위로 진행.

드래그 칸반은 이번 UI 필수 범위가 아니어서 구현하지 않았다. 서버 검색·학기 선택 등 미구현 기능을 활성 UI로 꾸미지 않았다.
상시 운영·자동 시작·DB 이전·별도 서버 이전은 미완료다. 현재 H2와 Mac 실행에 의존한다.


## 배경·글래스 수정 (최신)

현재 localhost:18371과 공개 도메인 모두 제공 WebP 배경과 수정한 반투명 UI를 실행한다.
사용자의 명시적 승인 후 공개 반영했다. Tunnel/메일/운영 DB를 변경하지 않았다.
자산은 `src/main/resources/static/images/backgrounds/`의 두 WebP이며 사용자 ZIP과 바이트 동일하다.
수정 코드는 공통 CSS, 두 자산의 익명 접근을 허용한 SecurityConfig, 그 경계의 HTTP 테스트뿐이다.
템플릿·Controller·서비스·DB 스키마는 이번 작업에서 변경하지 않았다.
배경 없음/불투명 카드/높은 alpha가 기존 원인이었고, 부모 시간표 배경과 로그인 전 자산 접근도 함께 보완했다.

10페이지 × 라이트/다크 × PC 1440×900/모바일 390×844에서 이미지 decode/반투명/blur/overflow 검사를 통과했다.
axe 위반은 0이나 이미지 위 명암은 각 검사에서 incomplete로 남았다. 합성 근사값과 실제 화면 검토를 별도로 기록했다.
로그인·할 일 생성/완료/메모 수정/삭제·메뉴 포커스·테마 reload를 브라우저에서 확인했다.
검증용 할 일은 삭제했고 별도 demo DB의 기존 샘플은 유지했다.
blur 미지원은 CSS supports 규칙을 제외한 시뮬레이션으로 확인했으며 실제 미지원 브라우저 검수는 하지 않았다.
상세: [GLASS_BACKGROUND_VERIFICATION.md](GLASS_BACKGROUND_VERIFICATION.md).
증거: Git 제외 `output/glass-backgrounds/`. 최신 미리보기 PID는 기존 `output/ui-glass/preview.pid`에 기록한다.
공개 archive를 덮어쓰는 일반 bootJar/clean을 사용하지 말고 위 preview init script 빌드 방식을 유지한다.


## 전국 대학·날씨 인수인계 (2026-11-09 최신)

- [UNIVERSITY_CALENDAR](UNIVERSITY_CALENDAR.md), [출처](UNIVERSITY_SOURCES.md), [WEATHER](WEATHER.md),
  [통합 검증](UNIVERSITY_CALENDAR_VERIFICATION.md)이 최신 기능·검증 기준이다.
- 대학 목록442캠퍼스/17시도, 공식2025기준 snapshot. 현재 운영 상태 전체를 검증한 명부가 아니며 홈페이지 없는18개는 링크를 숨긴다.
- 동양미래/연세신촌2개 ACTIVE 실제 수집 확인. 서울대/고려서울 PENDING, 그 밖은 MANUAL_ONLY.
- 대학별 일정은 source별 공유 DB 캐시. 공식 수집은 고정 허용 URL/정책/20초/2MB/15분 원문 캐시/900초 시도 제한.
- 현재 배포 전 미리보기는 source 전체 학년도 캐시 및 키 cohort 이관을 검증한다. 날짜 수정은 update, 모호한 반복 제목 변경은 실패/보존.
- /calendar 월별 복합 필터, /weather 학교 시도 대표지역 오늘+7일(30분 지역 캐시), 대시보드 요약.
- Open-Meteo 비상업 무료, 키 불필요. KMA 전용 feed 중단 때문에 best_match를 사용하며 기상청 직접 API라고 표시하지 않는다.
- 기본 배치는 매일04:00 Asia/Seoul, 초기 수집은 CALENDAR_SYNC_ON_STARTUP=true. 테스트/preview는 주기 배치 비활성.
- 공개 수동 수집/출처 편집 API는 없음. 운영자 시작 플래그로만 실행하고 기존 시도 간격을 따른다.
- 기존 사용자 FK null 이관·원래 테이블 데이터 보존을 두 이전 DB 복사본으로 확인했다. 운영 DB/실제 사용자 비밀번호 변경 없음.
- Java96/Node12/Python4, 독립 검토 수정 및 실제 브라우저/수집/예보 결과는 검증 문서 참조.
- preview DB: data/university-calendar-preview, PID: output/university-calendar/preview.pid (UI의 기존 preview.pid도 갱신).
- 공개 서버의 immutable 기존 release와 메일/Tunnel은 그대로다. 승인 전 교체하지 않는다.
- 안전한 빌드: ./scripts/gradle.sh --init-script scripts/preview.init.gradle test bootJar.
  이 init script를 이제 scripts/에 보관하여 Git 제외 output 파일에 의존하지 않는다.
- docs/superpowers/plans/2026-11-09-university-calendar.md의 완료 항목/남은 사항, source별 제약을 함께 읽는다.

다음3개: ①공개 배포 승인 및 초기 공식 수집 ②고려대/서울대 출처·일정 식별/취소 검증 ③실제 기기·스크린리더·장기 배치 검수.


## 학사일정·날씨 공개 반영 (2026-11-10 최신)

사용자가 명시적으로 승인해 검증된 JAR를 기존 public/SMTP 설정으로 실행했다.
이전 release와 종료 상태 운영 DB600권한 백업 후 nullable 학교 FK/신규 테이블을 이관했다.
실제 도메인 학교 검색과 CSS/JS일치, 모바일 검색·테마 유지·오류0 확인.
동양미래대/연세신촌 초기 수집 ACTIVE, CALENDAR_SYNC_ENABLED=true 및 초기수집 플래그로 기동했다.
일일04:00 KST 벽시계 실행은 이후 운영 시각에 관찰할 항목이다. Mac/앱이 실행 중이어야 한다.
기존 계정은 학교가 미선택이므로 /profile에서 선택하면 /calendar, /weather, 대시보드 요약을 사용한다.
실제 사용자 비밀번호로 재로그인하거나 운영에 테스트 계정을 만들지는 않았다. 실제 메일도 추가 발송하지 않았다.
배포 증거·백업은 output/deployments/latest-path.txt와 해당 deployment.json. 공개 상세는 PUBLIC_DEPLOYMENT_2026_11_10.md.

## 서울대·고려대 연동 추가 — 2026-11-10 최신

API 현황 조사는 읽기 전용으로 완료했고, 이후 사용자가 별도로 승인한 두 학교 연동 코드를 구현했다. 서울대 대표홈 canonical 경로와 정상 HTTPS, 고려대 학사팀 표의 실제 종료일을 확보했다. 로컬 실제 수집 모두 ACTIVE, Java106/Node12/Python4 및 Chrome8조합 통과. 추가분은 공개 미배포이며 운영 DB·메일·Tunnel·기존 표준 JAR를 유지한다.

자세한 범위·원본 출처·남은 문제는 SNU_CALENDAR_SOURCE.md, KOREA_CALENDAR_SOURCE.md, SNU_KOREA_VERIFICATION.md를 따른다. 오래된 로그인 폼 재제출 시 기존 오류 화면 errorCode 모델 누락이 발견되어 별도 수정/검증이 남는다. 미리보기 PID는 output/snu-korea/preview.pid 및 기존 preview.pid에 기록했다.

다음 우선순위: 추가 연동 공개 반영 승인, 기존 오류 화면 회귀 수정, 출처 변경/취소 관리와 장기 배치 관찰.

## 서울대·고려대 공개 배포 완료 — 2026-11-10 07:19 KST

이후 사용자가 공개 반영을 승인하여 추가분 배포를 완료했다. 기존 JAR/종료 상태 운영 H2를0600백업 후 새 불변 release로 실행, public/SMTP/Cloudflare 설정 유지. 공개 학교 검색에서 서울대 관악·고려서울·기존 동양미래·연세신촌 모두 ACTIVE 확인. 공개 브라우저 학교 검색/모바일/다크reload·로그인 보호 경로 검증. 실제 사용자 재로그인·메일 추가 발송·다음04:00 배치 관찰은 미수행이다.

회귀106개/빌드 성공. release 및 백업/검증 경로는 output/deployments/latest-path.txt와 deployment.json, 상세는 SNU_KOREA_VERIFICATION.md를 따른다. 기존 오류 화면 회귀 수정과 출처 변경/취소 관리·장기 배치 관찰이 남는다.

## 외부 API3종 통합 — 2026-11-10 최신

- 사용자 새 지시서에 따라 현황 조사 후 API_INTEGRATION_PLAN.md를 작성하고 기존 구조를 확장했다. 상태/키/실제 연결은 API_STATUS.md, 최종 증거는 API_INTEGRATION_VERIFICATION.md가 기준이다.
- 실제 공식 대학 표준데이터442캠퍼스 재사용·서버 갱신 확인. nullable schoolType/지역·대학·전문대학 필터, 가입/설정 공통 선택기 연결. 검색당 외부 호출 없음. 기존4교 ID/FK/Provider 보존.
- FullCalendar Standard6.1.20/ko/Luxon3.7.2/무료 timezone plugin6.1.20을 로컬 정적 제공. GET /api/calendar/events에 본인 개인/학교/현재팀/수업/캐시 특일정보를 집계한다. 최대93일·종일 end제외·KST·no-store, 기존 수정 폼·CSRF·소유권 유지. nonce CSP로 동적 스타일만 허용.
- KASI3개 operation client/XML·JSON/페이지·중복 검증/연간 KASI·MOCK 분리 캐시/실패 보존 구현. KASI_SERVICE_KEY 미설정으로 실제 인증 호출 BLOCKED. 별도 preview에서만 Mock을 명시적으로 표시한다.
- Java132/Node12/Python4 및 별도 학교 선택기 회귀 통과. Chrome16조합/CRUD/학교변경·복원/조회차단·재시도 통과. 최종4개 a11y 검사 위반0이지만 이미지 명암 등 incomplete와 실기기·스크린리더 검수가 남는다. QA용 일정2개 삭제 후 조회로 제거 확인.
- 로컬 http://127.0.0.1:18371/calendar, data/api-integration-preview-20261110, PID output/api-integration/preview.pid. 최종 preview의 주기 배치/초기수집/대학갱신/메일 비활성, 캐시 Mock 읽기만 사용한다. 임시 브라우저 종료.
- 공개 미배포: 운영 release1219678e550428378b614ca3471f2a003552ac603e4882cd37da3797c152fb34와 운영 DB·SMTP·터널 유지. 원격 push/회사 프로젝트/시스템 설정 변경 없음.
- 재시작 시 기본 snapshot은 기존 학교 상세를 덮어쓰지 않고 누락 유형만 보완한다. APP_UNIVERSITY_REFRESH_ON_STARTUP=true일 때만 고정 공식 다운로드 갱신. 원천 총1995행이 바뀌면 안전하게 거부하므로 공식 원천 재검토 필요.
- .env.example은 예시이며 자동 dotenv 로더는 없다. KASI 실제 연결에는 무료 활용신청 후 프로세스 환경변수 KASI_SERVICE_KEY와 최초 HOLIDAYS_SYNC_ON_STARTUP 설정이 필요하다. 키를 채팅/Git/브라우저에 넣지 않는다.

다음3개: 특일정보 무료 키 연결/실제 수집 검증, 사용자 승인 후 신규 통합 공개 반영, 첫 주기 배치 및 실패/백업 복원 운영 관찰. 기존 오류 화면 errorCode 문제는 미수정이다.

### 특일정보 키 발급 후 입력 준비

사용자가 키 발급을 완료했다고 알려 configure-access.py에 --kasi 비표시 입력을 추가했다. Git 제외 .runtime/kasi-key에0600저장, 기존 run-configured.py가 환경변수로 전달하며 인수/로그로 출력하지 않는다. Python6개 통과. 실제 키 입력 및 인증 응답은 아직 검증 전이며 공개 서버를 재시작하지 않았다. 키 입력이 끝나면 분리 preview의 Mock을 끄고 실제 올해/내년3분류 수집·기존 캐시/권한·달력 표시를 확인한다. 키를 채팅으로 요청하지 않는다.

### 특일정보 실제 연결 완료 — 최신

사용자 키 입력 후 실제 검증 요청에 따라 preview의 Mock을 끄고 환경변수로 키를 전달했다. 닫힌 preview DB0600백업 후 실제3분류 수집/캐시 저장 성공:2026년103건(휴일표시22),2027년137건(휴일표시24). 대체공휴일 포함·중복ID 없음·mock=false·공식출처 확인. PC/다크모바일에서2026-03-02 대체공휴일 상세 확인, 콘솔/서버 오류 및 키 로그 노출 없음. 실제 상태 VERIFIED이며 이전 BLOCKED/MOCK 기록을 대체한다. 원천별 MOCK 캐시는 분리 보존되지만 현재 조회하지 않는다.

미리보기 PID는 output/api-integration/preview.pid, DB는 기존 분리 DB, 현재 실제 KASI 모드·04:15 KST 갱신 설정이다. 공개 release/운영 DB/SMTP/Tunnel은 그대로이며 신규 통합 공개 배포는 별도 승인 필요. 상세: KASI_LIVE_VERIFICATION.md. 다음 우선순위는 승인 후 공개 배포, 첫04:15 배치 관찰·갱신 실패/복원 검수다.


## FullCalendar·실제 특일정보 공개 배포 완료 — 2026-11-10 08:07 KST

사용자 명시적 승인으로 새 통합을 공개 반영했다. Java132/Node12/Python6 통과 후 이전 JAR/정상 종료 운영 H2를0600백업하고 동일 DB·public/SMTP·KASI 환경으로 불변 JAR를 실행했다. 실제 공개 서버의 공식 KASI 캐시2026년103건/2027년137건 저장 로그, 기존4교 ACTIVE, 공개 JS/CSS/무료 vendor=release 바이트 일치, 공개 필터/모바일/다크reload·익명 로그인 보호 확인. 운영 테스트 계정 생성/실사용자 로그인/메일 추가 발송은 하지 않았다.04:00 학사/04:15 특일정보 Asia/Seoul 배치 설정이며 차기 도달 실행은 미관찰.

release18d38d8d2437897e770e03fcfcac71ca9bf6209fe124e8c10db305d3c4fb4de4, 증거/백업 output/deployments/20261110-080711-fullcalendar-holidays 및 latest-path.txt. 키값을 로그/문서에 기록하지 않았다. 현재 공개 반영 상태/한계는 PUBLIC_FULLCALENDAR_DEPLOYMENT_2026_11_10.md가 최신 기준이다. 다음은 실사용자 달력 확인·첫 배치 관찰·실패/복원 검수이며 기존 오류 화면 errorCode 항목은 별도다.
