# 초기 MVP 검증 기록 — 2026-11-08

현재 후순위 확장 검증은 [LATE_FEATURES_VERIFICATION](LATE_FEATURES_VERIFICATION.md)을 참고한다. Java 38개 + Node 3개 통과.

## 자동 검증

최종 명령 `./scripts/gradle.sh clean test bootJar` → **BUILD SUCCESSFUL**, 25 tests, 0 failures/errors/skips.
로그: `output/verification-build.log`. HTML: `build/reports/tests/test/index.html`.

| 테스트 | 수 | 검증 범위 |
|---|---:|---|
| StartupTest | 1 | 공개 한국어 로그인 HTML |
| PlatformIntegrationTest | 18 | 실제 Spring/H2/MockMvc, 인증/CSRF/소유권, 수업·4종 일정 CRUD, 입력 검증, 팀 생성/참가/팀장 권한/담당 배정/탈퇴/삭제, XSS 이스케이프, 전 화면 렌더 |
| CommittedFlowTest | 2 | 테스트 외부 트랜잭션 없는 독립 HTTP 커밋·조회·롤백·Mustache URL, 별도 동시 트랜잭션의 팀원 제거/배정 경쟁 |
| DemoSeedTest | 1 | demo 프로필 계정 2개, 4종 일정, 팀원과 배정 작업 샘플 |
| ViewsTest | 3 | 3일 경계·시간대·완료 항목 제외·미배정·선택된 폼 상태 |

추가: ShellCheck(3개 셸 스크립트) exit 0, Python HTTP 스모크 스크립트 구문 검사 exit 0.
독립 읽기 전용 코드 리뷰에서 경쟁 상태 1건 발견. 재현 테스트 RED → 부모 팀 행 잠금 수정 → GREEN.
리뷰 후 수정 라운드 1회. 동시 배정·탈퇴 테스트는 실제 두 커넥션의 트랜잭션으로 수행했다.
소프트웨어 동작 검증이며 운영 보안 감사나 수업 최종 승인에 해당하지 않는다.

## 실제 실행과 재시작

빌드된 JAR를 Java 21로 `127.0.0.1:18371`, demo 프로필에서 시작했다.
요청한 포트 외 기존 프로세스는 건드리지 않았다(18080은 사용 중이어서 선택하지 않음).

`python3 scripts/http-smoke.py create --url http://127.0.0.1:18371` → PASS.
JAR 정상 종료·재시작 후 `python3 scripts/http-smoke.py verify --url http://127.0.0.1:18371` → PASS.
실제 세션 로그인과 POST 저장, 파일 H2 재시작 후 동일 할 일 조회를 확인했다.
자격증명 상태 파일은 Git 제외 output/에 0600으로 저장했다. 보고서에는 비밀번호를 기록하지 않는다.

## 실제 Chrome

분리된 임시 세션, 기존 로그인 프로필 없이 실행. 확인 후 세션 종료.

- 팀장 이메일/비밀번호 로그인 → 샘플 대시보드.
- 팀 작업 수정 폼 → 상태 완료 저장 → 팀 진행률 33%에서 66%로 변경.
- 개인 할 일 제목·마감·우선순위·메모 입력 → 목록에 실제 저장.
- JAR 재시작 후 팀원 로그인 → 팀 목록/상세 확인, 관리 버튼 없이 탈퇴 버튼만 표시.
- 일반 팀원이 팀 수정 URL 직접 접근 → 오류 403과 팀장 전용 안내.
- 390px 모바일: 할 일·팀 상세·시간표 document.scrollWidth=390, 시간표 내부 scrollWidth=980.
- 데스크톱·모바일 스크린샷을 열어 육안 확인. `output/playwright/`.

브라우저 CLI의 datetime-local fill이 값을 설정하지 않아 날짜 필드만 DOM value/input/change로 입력했다.
제출은 실제 버튼 클릭·HTML 폼·CSRF·HTTP 처리였다. 날짜 선택 팝업의 수동 조작은 검증하지 않았다.
스크린리더, 전체 브라우저 조합, 운영 부하·침투 테스트·MySQL 검증은 하지 않았다.
검증용 서버와 임시 브라우저는 종료했으며 상시 서비스/자동 실행을 등록하지 않았다.
