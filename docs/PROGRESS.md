# 최신 — 2026-11-14 공개 배포 완료

사용자 승인으로 8개 고도화 영역을 https://campus.setda1494.dev 에 배포했다. 기존 운영 DB/비공개 설정 보존, 오프라인 백업 및 별도 경로 복구 조회 성공. 공개 일반 QA 로그인·저장·40화면·새로고침 15회 확인, 오류 0, 임시 데이터 정리 완료. PID 67998 / release SHA `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 운영 관리자 ID 미지정 기본 차단 유지. [배포 상세](DEPLOYMENT_20261114.md).

---

# 최신 진행 — 2026-11-13 통합 고도화

브리핑·시간표/공강·학습계획·알림센터·팀 칸반/댓글·개인화·학사 변경 추적·관리자 운영 상태를 로컬 구현. Java 151/Python 2 성공, 브라우저 40화면 확인. **공개 도메인 미배포**. 운영 DB 보존. 세부 내용은 [ENHANCEMENT_RESULTS.md](ENHANCEMENT_RESULTS.md), 관리자/백업 절차는 [OPERATIONS.md](OPERATIONS.md). 다음 작업은 승인된 공개 반영 및 실제 학사 변경 확인.

---

# 진행 기록

최신 후속 완료: ‘함께 쓰는 도구 → 사이트 코드’203개 파일의 로그인 사용자용 읽기 전용 검색/열람을 공개 반영했다. 운영 키·비밀번호·DB·로그 제외, 실제 키 변형 비포함 대조·독립 검토·Java140개 통과. 로컬/공개 양테마·양크기/가림·HTML 텍스트 표시·비공개 경로404 확인. 공개 새 버전에서 완전한 문서 재로드24회 로그인 풀림0·세션 동일. 상세 SOURCE_VIEWER.md.

최신 검증(2026-11-10): 공개 전용 일반 계정 실제 로그인/FullCalendar16조합/공휴일·대체공휴일·학교 일정 확인. favicon의 익명 로그인 쿠키 덮어쓰기 경쟁조건을 정적 응답으로 수정, RED→GREEN 및Java133개 통과 후 안전 배포. 기존 사용자 데이터·메일·키 유지. 실제 Spring cron 발화와 공식 API 저장은 별도 메모리DB에서 두 배치 모두 통과, 운영 스케줄러 및 시스템 절전sleep0 확인. 운영 첫 정시 실행은2026-11-11 04:00/04:15 KST로 관찰 전. 상세는 [PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md](PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md).

- 2026-11-08: 새 디렉터리와 codex/university-mvp 브랜치 생성. 기존 파일/수업 예제 없음. Java·Gradle 없음, Git 2.54.0, macOS 27.2 arm64. 다른 DB/컨테이너는 조회·변경하지 않음.
- Phase 1: StartupTest 초기 RED(한국어 로그인 미구현) → GREEN 1/1.
- Phase 2–4: 통합 계약 18개 RED → 인증 연결 후 2/18 → 전체 연결 후 11/19 → 테스트 트랜잭션의 JDBC 관측 전 flush를 보완해 전체 19/19, bootJar 성공.
- 독립 읽기 전용 코드 리뷰: 소속 변경과 작업 배정의 경쟁 상태 P2 1건. CommittedFlowTest로 실제 재현(독립 HTTP 흐름 성공, 경쟁 상태 실패) 후 부모 팀 PESSIMISTIC_WRITE 잠금 적용 중.
- 샘플 데이터 테스트 RED 확인. demo 프로필 전용 DB와 환경변수 비밀번호로 구현.
- 리뷰 보완 완료: 별도 트랜잭션 경쟁 상태 RED → GREEN, 독립 HTTP 커밋/닫힌 persistence context 렌더링 성공.
- Phase 5 최종: `clean test bootJar` 성공, 총 25개(Startup 1, 통합 18, 독립 커밋/동시성 2, 샘플 1, 단위 3), 실패/오류/생략 0.
- 실제 Chrome: 팀장 로그인, 팀 작업 완료 저장(진행률 66%), 개인 할 일 저장, 팀원 로그인과 팀장 수정 URL 403 확인. 모바일 390px 본문 가로 넘침 없음.
- JAR 실제 시작 → HTTP 가입/로그인/저장 PASS → 정상 종료/재시작 → 같은 항목 조회 PASS.
- ShellCheck와 Python 구문 검사 성공. 검증용 서버·브라우저 종료. 실행 방법·미완료·Git 상태는 HANDOFF/README, 검증 한계는 VERIFICATION에 기록.
- 신규 프로젝트라 기존 코드 그래프가 없고 모듈을 직접 구분할 수 있어 Graphify 추출은 생성하지 않았다. 다른 저장소 스캔 없음.


## 후순위 기능 확장 (2026-11-08)
- 사용자 요청: 사이트 내 알림·팀 실시간 채팅·로컬 AI 추천. 기존 기능과 실행 서버 유지.
- 새 HTTP 계약 테스트 7개와 AI 경계 테스트 4개 RED 확인 후 구현.
- 알림 읽음 상태 DB 저장, 본인 마감/배정 작업만 노출. 채팅 저장/SSE/팀원 소속·세션 검증 추가.
- 로컬 Ollama qwen3:8b만 호출, 최소 개인 일정·JSON 응답 검증·오류/동시성 제한 구현.
- 독립 읽기 전용 리뷰: 채팅 POST/SSE 순서 역전, emitter 종료 경쟁 상태 2건. RED 재현 후 수정.
  추가 bfcache 연결 복구도 Node RED→GREEN. 수정 라운드 1회.
- 실제 모델 첫 호출에서 검증 거부(502) 확인. 허용 일정 ID enum·추천 개수·시간 범위를 스키마에 제한,
  경계 테스트 RED→GREEN 후 실제 HTTP 요청에서 정상 로컬 AI 생성 PASS.
- 최종 clean test bootJar 성공: Java 38개 + Node 3개, 실패/오류/생략 0.
- 실제 독립 HTTP 세션 2개로 SSE 전달·실시간 소속 제거 이벤트·이후 404·읽음 저장 PASS.
- 기존 일반 8080 서버 종료 상태에서 data/unilife 백업 후 새 JAR 실행, HTTP 200 확인.
- 원격/유료 API·모델 설치·시스템 설정·SETDA·다른 프로젝트 변경 없음.

## 무료 계정 복구 (2026-11-08)
사용자 요청으로 코드 기반 이메일/비밀번호 찾기와 선택 Gmail SMTP 재설정 구현.
54 Java + 3 Node + 3 Python 테스트 통과. 독립 리뷰의 인증/재설정 경쟁 P1을 RED→GREEN으로 수정(1회).
실제 HTTP 코드 복구 흐름·기존 세션 차단, Chrome 코드 발급/모바일 미설정 안내 확인.
사용자가 campus.setda1494.dev와 Gmail 선택. 프로젝트 내부 cloudflared 준비, 실제 토큰/SMTP 설정/외부 접속은 대기.
현재 8080 서버에 새 코드 반영·실행 유지. DB 종료 상태 백업. 세부 검증과 제한은 ACCOUNT_RECOVERY_VERIFICATION.md.


## Campus Glass Minimal UI (2026-11-08, 최신)

- 공통 CSS 토큰·라이트/다크 저장·제한적 glass·6개 메뉴·반응형 레이아웃 구현.
- 대시보드 Bento, 월~금/주말 보존 시간표, 할 일 완료 체크와 필터, 인증·복구·설정 등 기존 화면 정돈.
- Controller 변경은 표시 데이터와 제목에 한정. business/domain/config/의존성 46개 파일은 사전 archive와 동일.
- 삭제 확인창의 비동기 close 의존 문제를 재현하고 submit 기반 처리로 수정. Node RED→GREEN, 실제 삭제 확인.
- Java 57 + Node 12 + Python 4 통과, preview 전용 이름 bootJar 성공. 실제 Chrome 테마·폼·모바일 포커스·완료 전환 검증.
- 자동 접근성 검사/제한·증거는 UI_VERIFICATION.md, 구현 규칙은 UI_DESIGN_SYSTEM.md.
- 초기 일반 bootJar가 실행 중 archive를 덮어써 공개 서버 리소스 오류 발생. 사전 UI release 복구·동일 DB 재시작 후 확인.
  launcher를 해시별 불변 JAR 실행으로 수정하고 회귀 테스트 추가. 이후 UI 빌드는 별도 archive 사용.
- 사용자가 외부 PC 접속·메일 수신·로그인을 확인한 상태. 공개 사이트는 기존 디자인으로 복구/유지, UI 배포는 승인 대기.
- localhost:18371에 별도 demo DB 미리보기 유지. 원격 push·커밋·UI 배포·서비스 자동 등록 없음.


## 배경 적용·글래스 복구 (2026-11-08 최신)

- 제공 ZIP의 light/dark WebP 2개를 변형 없이 정적 자산에 추가.
- 수정 전 브라우저에서 background-image:none, 대시보드 7개 중 6개 카드가 불투명/블러 없음 확인.
- 공통 CSS에 배경·영역별 반투명·18px blur/saturate·불투명 fallback 적용. 시간표 부모 배경도 수정.
- 로그인 전 배경 요청 302를 HTTP 테스트로 재현(RED). 두 이미지 URL만 permitAll로 추가해 GREEN.
- 배경의 밝은 위치에 대한 별도 명암 계산 후 보정층/패널 밖 글자색 조정.
- Java 58 + Node 12 + Python 4 통과. 로컬 1440×900/390×844, 10페이지×2테마×2크기 검증.
- 자동 접근성 검사 위반 0; 배경 이미지 명암은 자동 판정 incomplete이므로 근사 합성 계산/시각 검토와 구분해 기록.
- 공개 기존 디자인·실사용 DB·Tunnel/Gmail 설정 유지. 새 UI 배포·Git push/commit 없음.
- 상세 결과/증거/미검증 항목: GLASS_BACKGROUND_VERIFICATION.md.


## 공개 배포 승인·반영 (2026-11-08 최신)

- 사용자가 공개 반영 질문에 명시적으로 동의하여 검증된 UI/배경 JAR 배포.
- 이전 release 보관, 운영 서버 정상 종료 후 H2 파일 0600 백업, 기존 public/SMTP 설정으로 실행.
- 공개 /login·CSS·두 WebP HTTP 200, 자산과 현재 소스 바이트 일치 확인.
- 실제 도메인 Chrome: light PC 1440×900, dark 모바일 390×844의 이미지 decode/반투명/blur/넘침 없음,
  테마 버튼 전환·reload 유지 및 브라우저 오류 0 확인.
- 사용자 실제 계정 로그인/메일 발송을 이번 배포에서 다시 실행하지는 않았다. 기존 설정/인증과 이전 회귀 테스트 유지.
- 배포 증거/이전 JAR/종료 상태 DB 백업: output/deployments/ (Git 제외). Tunnel/DNS 변경 없음.


## 전국 대학·공식 학사일정·한국 지역 날씨 (2026-11-09 최신)

- 중단된 학교 선택/달력 개발을 복구하고 공식 snapshot442캠퍼스(대학262/전문대학180) 검색/가입/프로필 선택 연결.
- 학교 nullable FK 및 공통4개 학사 엔티티/공급자/일일04:00 KST 스케줄·캐시·락·실패 이력 구현.
- 동양미래대·연세대의 실제 공식 수집/표시 확인. 고려대 종료일 미확인, 서울대 정책 접근 미검증은 PENDING.
- 통합 캘린더에 공식/개인/수업/과제/시험/본인 팀 일정 필터 연결.
- 당일/7일 한국 대표지역 날씨 구현. 무료 Open-Meteo 비상업용, API 키 불필요, 기상청 직접 API 아님.
- 독립 리뷰의 lazy학교 참조/반복 제목 identity 문제를 RED→GREEN으로 수정. 학년도 경계 보강 후 Java96+Node12+Python4 통과.
- 실제 Chrome32조합, 가입/학교 변경/연동·미지원/예보 확인. 두 이전 DB 복사본 이관 후 기존 행 해시 유지.
- 새 기능은 분리 로컬 preview, 기존 공개 release/운영 DB/터널/메일 유지. 배포 승인 대기.
- 구조/설정/제한은 UNIVERSITY_CALENDAR.md·WEATHER.md, 검증은 UNIVERSITY_CALENDAR_VERIFICATION.md 참조.


## 학사일정·날씨 공개 배포 (2026-11-10)

- 사용자 명시적 승인 후 테스트된 새 JAR 반영. 이전 JAR/종료 상태 운영 H2를600권한으로 백업.
- 기존 public 프로필/운영 DB/SMTP 유지, Cloudflare·DNS·메일 설정 변경 없음.
- 동양미래대·연세신촌 초기 수집 ACTIVE, 매일04:00 Asia/Seoul 활성.
- 공개 로그인/가입/학교 검색/새 CSS·JS HTTP200·소스일치, 실제 모바일 검색/다크reload/오류0 확인.
- /profile·/calendar·/weather의 비로그인 요청은 로그인으로 이동 확인. 실제 사용자 계정/메일 재검증은 미수행.
- 기존 사용자의 학교 선택/저장 후 새 기능 사용 안내. Git commit/push 없음.

## 서울대·고려대 연동 추가 — 2026-11-10 최신

- 읽기 전용 API 조사 후 사용자 별도 승인에 따라 두 Provider/고정 GET 소스를 추가했다.
- 서울대 대표홈 canonical 경로와 정상 JDK HTTPS 확인, 고려대 학사팀 표에서 실제 종료일 확보. 로컬 실제 수집 모두 ACTIVE.
- Java106/Node12/Python4 통과, Chrome 두 학교×두 테마×두 크기8조합 확인. 기존 개인·팀 데이터 표시 유지.
- 추가분은 공개 미배포. 공개 기존2교 ACTIVE/서울대·고려대 PENDING, 표준 JAR·운영 DB·메일·Tunnel 유지.
- 상세: SNU_CALENDAR_SOURCE.md, KOREA_CALENDAR_SOURCE.md, SNU_KOREA_VERIFICATION.md. 미리보기 PID는 output/snu-korea/preview.pid 및 기존 preview.pid에 기록.
- 오래된 로그인 폼 재제출 시 기존 오류 페이지 errorCode 누락 발견. 별도 수정/회귀 검증 항목으로 남겼다.
- 다음 우선순위: 추가 연동 공개 반영 승인, 기존 오류 화면 회귀 수정, 출처 변경/취소 관리와 장기 배치 관찰.

## 서울대·고려대 공개 배포 완료 — 2026-11-10 07:19 KST

- 사용자 명시적 승인 후106개 회귀 테스트/빌드 재확인, 기존 서버 정상 종료·운영 H2 및 JAR0600백업 후 새 불변 release 실행.
- 공개 도메인의 서울대 관악/고려서울 모두 ACTIVE. 기존 동양미래/연세신촌 ACTIVE 유지.
- public 프로필/운영 DB/메일 비공개 설정/터널 유지. 매일04:00 KST 배치와 최초 수집 활성.
- 실제 HTTPS Chrome 학교 검색·모바일·다크reload·오류0, 로그인 보호 경로 확인. 운영 사용자 로그인/메일 추가 발송/차기04:00 배치 관찰은 미수행.
- 상세 및 남은 오류 화면 항목은 SNU_KOREA_VERIFICATION.md. 증거: output/deployments/20261110-071904-snu-korea.

## 외부 API3종 통합 — 2026-11-10 최신

- Phase0 조사/계획 문서 작성 후 대학 유형·지역 필터/고정 공식 다운로드 캐시 갱신을 추가했다. 별도 서버 실제442캠퍼스 갱신 확인, 기존 ID/FK 보존.
- FullCalendar 무료 로컬 번들/한국어/KST·월주일목록·상세·기존 폼 CRUD 연결. 통합 JSON 조회는 Principal 기준·최대93일·end제외·no-store·학교/팀/개인 권한 보존.
- 특일정보3종 수집/연간 캐시/Mock분리/전체 성공 시 반영/실패 보존 구현. 실제 키 없음 BLOCKED, 예시만 MOCK.
- 독립 검토에서 반복 페이지가 캐시를 축소할 수 있는 문제를 찾아 중복 거부/보존 테스트로 보완. nonce 모델 충돌/Mock 문구/실제 a11y 지적 사항 수정.
- Java132/Node12/Python4 및 선택기 회귀 통과, Chrome16조합/CRUD/필터/오류복구 확인. 최종a11y4개 위반0, 이미지 명암 등 incomplete 및 실기기 검수는 남음.
- 공개 서버/운영 DB/메일/Tunnel 유지, 신규 미배포. 상세는 API_INTEGRATION_PLAN.md, API_STATUS.md, API_INTEGRATION_VERIFICATION.md, HANDOFF.md 참조.


## 특일정보 실제 인증 연결 완료 — 최신

키 입력 후 공식3개 분류 실응답 수집/DB캐시 저장을 확인했다.2026년103건/2027년137건 통합 항목, 대체공휴일 포함·중복ID 없음·Mock OFF. PC/다크모바일 달력의2026-03-02 대체공휴일/공식 출처 확인. 콘솔/서버 오류·키 로그 노출 없음. 기존 preview DB 종료 백업 후 분리 DB만 갱신했고 공개 서버/운영 DB는 유지했다. 현재 상태 VERIFIED, 상세 KASI_LIVE_VERIFICATION.md. 신규 통합 공개 배포/차기04:15 배치 관찰은 미수행.


## FullCalendar·실제 특일정보 공개 배포 완료 — 2026-11-10 08:07 KST

사용자 명시적 승인으로 새 통합을 공개 반영했다. Java132/Node12/Python6 통과 후 이전 JAR/정상 종료 운영 H2를0600백업하고 동일 DB·public/SMTP·KASI 환경으로 불변 JAR를 실행했다. 실제 공개 서버의 공식 KASI 캐시2026년103건/2027년137건 저장 로그, 기존4교 ACTIVE, 공개 JS/CSS/무료 vendor=release 바이트 일치, 공개 필터/모바일/다크reload·익명 로그인 보호 확인. 운영 테스트 계정 생성/실사용자 로그인/메일 추가 발송은 하지 않았다.04:00 학사/04:15 특일정보 Asia/Seoul 배치 설정이며 차기 도달 실행은 미관찰.

release18d38d8d2437897e770e03fcfcac71ca9bf6209fe124e8c10db305d3c4fb4de4, 증거/백업 output/deployments/20261110-080711-fullcalendar-holidays 및 latest-path.txt. 키값을 로그/문서에 기록하지 않았다. 현재 공개 반영 상태/한계는 PUBLIC_FULLCALENDAR_DEPLOYMENT_2026_11_10.md가 최신 기준이다. 다음은 실사용자 달력 확인·첫 배치 관찰·실패/복원 검수이며 기존 오류 화면 errorCode 항목은 별도다.
