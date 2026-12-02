# Campus Glass Minimal 검증 — 2026-11-08

## 결과와 범위

로컬 소스·미리보기에서 구현을 검증했다. 공개 사이트는 새 UI 배포 승인 대기 상태다.
의존성/서비스/도메인/설정 46개 파일은 사전 archive와 바이트 동일하다.
표시 데이터 Controller, Mustache/CSS/JS, 테스트, launcher의 실행 archive 보호 및 문서를 변경했다.

## 자동 테스트

| 검사 | 결과 | 증거 (Git 제외 output/ui-glass/) |
| --- | --- | --- |
| Gradle test / bootJar | Java 57, 실패/오류/생략 0, BUILD SUCCESSFUL | final-preview-build.log, build/test-results/test/ |
| Node | 12 통과 | final-js.log |
| Python | 4 통과 | final-python.log |

기존 Java 54개에 표시/완료 전환/시간표/테마 경로 회귀 3개를 추가했다.
할 일은 렌더링된 실제 form을 POST해 제목·다중행 메모·우선순위·수업·마감이 DONE/PLANNED 전환에도 보존되는지 확인했다.
Node는 기존 채팅 3개 + 테마 6개 + 확인창 3개다.
확인창의 비동기 close 이벤트 의존 문제는 RED 재현 후 form submit 처리로 수정했다.
Python은 기존 비공개 설정 3개 + 실행 archive 불변성 1개다.

## 실제 Chrome 확인

고정된 로컬 agent-browser와 별도 임시 세션으로 로컬 미리보기만 조작했다.

- 첫 방문 light, 버튼 dark 전환, 새로고침/페이지 이동 후 저장값 유지.
- 설정에서 명시적 light 선택·새로고침, 프로필 저장 후 role=status 토스트 확인.
- 데스크톱 대시보드/시간표/목록, 390×844 모바일 세로 배치와 가로 넘침 없음 확인.
- 모바일 메뉴 열기 → 본문 inert/포커스 제한 → Tab 순환 → Escape 닫기/포커스 복귀 확인.
- 실제 할 일 완료 변경, 전체/미완료/완료 필터, 다중행 메모 보존 확인.
- 삭제 취소 시 유지, 확인 시 실제 삭제 및 목록 재조회 확인. 검증용 임시 할 일은 삭제했다.
- 월~금 시간표와 주말 펼침 영역이 공존하며 기존 수업/CRUD 링크를 유지한다.

## 자동 접근성

axe 4.12.1, 15개 인증 화면 × 2테마 × 데스크톱/390px 모바일 = 60개 조합에서 위반 0.
대상: 대시보드, 수업, 과제, 시험, 할 일, 팀 목록/상세/채팅/작업 폼, 설정, 알림, 추천,
복구 설정, 수업/일정 등록. 증거: a11y-report.json, mobile-a11y-report.json 및 각 axe JSON.
짧은 데스크톱 높이에서 시험/복구 2페이지 × 2테마는 잘린 사이드바 글자 때문에 명암 판정 incomplete가 각각 1개 있었다.
1440×1000 전체 영역으로 재검사한 4조합은 violations/incomplete 모두 0(axe-*-final.json).
테마 전환 중간 프레임을 검사한 별도 탐색 기록은 최종 판정에 사용하지 않았다. 최종 재검사는 전환 종료 후 수행했다.

추가로 로그인/가입/이메일 찾기/비밀번호 찾기/새 비밀번호 설정의 모바일 2테마 10개 조합을 검사했다.
로그인/가입의 바깥 설명문이 landmark 밖에 있던 best-practice 위반을 발견해 footer로 변경했고 재검사했다.
최종 10개 조합 violations/incomplete 모두 0. auth-a11y-report.json 및 axe-auth-*.json에 기록했다.
자동 검사는 실제 스크린리더 사용성 또는 WCAG 전체 준수 인증을 의미하지 않는다.

## 공개 서버 보존과 장애 복구

초기 일반 bootJar가 실행 중인 JAR를 덮어써 공개 서버의 정적 리소스·로그인에 오류를 발생시켰다.
사전 UI 소스 archive로 기존 release를 복구하고 같은 DB/공개 설정으로 재시작했다.
종료 상태 DB를 0600 권한으로 백업했으며 새 UI 데이터는 별도 demo DB에만 저장했다.
launcher는 이제 SHA256 이름의 불변 archive를 실행하고, UI 빌드는 별도 archive 이름을 쓴다.
후속 preview 빌드 이후 공개 /login과 /css/app.css HTTP 200, 공개 CSS=사전 UI CSS 바이트 일치를 확인했다.
Cloudflare 토큰·Gmail 비밀값은 문서/출력에 기록하지 않았다. DNS/Tunnel 프로세스는 변경하지 않았다.

## 미검증/미완료

- VoiceOver 실제 읽기 순서, Safari/Firefox/실제 휴대폰, blur 미지원 브라우저의 시각 검수.
- reduced-motion은 CSS 구현 완료, OS 설정을 바꾼 실기 검수는 미수행.
- 공개 사이트의 새 디자인·전체 브라우저 회귀: 사용자 승인 후 진행.
- 새 UI에서 실제 Gmail/실제 AI 재호출은 하지 않았다. 기존 기능의 이전 검증과 사용자 수신/로그인 확인을 구분한다.
- 자동 시작·상시 운영·Mac 재부팅 후 복구는 이번 UI 범위에서 변경하지 않았다.

스크린샷: output/ui-glass/dashboard-final-light.png, dashboard-final-dark.png, todos-mobile-dark.png.

## 변경 파일

기존 파일 변경:

- `src/main/java/kr/ac/unilife/web/AuthController.java`
- `src/main/java/kr/ac/unilife/web/PlannerController.java`
- `src/main/resources/static/css/app.css`
- `src/main/resources/static/js/app.js`
- `src/main/resources/templates/courses.mustache`
- `src/main/resources/templates/dashboard.mustache`
- `src/main/resources/templates/error.mustache`
- `src/main/resources/templates/items.mustache`
- `src/main/resources/templates/login.mustache`
- `src/main/resources/templates/partials/footer.mustache`
- `src/main/resources/templates/partials/header.mustache`
- `src/main/resources/templates/partials/item-summary.mustache`
- `src/main/resources/templates/partials/recovery-header.mustache`
- `src/main/resources/templates/profile.mustache`
- `src/main/resources/templates/register.mustache`
- `docs/HANDOFF.md`
- `docs/PROGRESS.md`
- `scripts/run-configured.py`

신규 파일:

- `src/main/resources/static/js/theme.js`
- `src/main/resources/templates/partials/assets.mustache`
- `src/main/resources/templates/partials/auth-footer.mustache`
- `src/main/resources/templates/partials/auth-header.mustache`
- `src/main/resources/templates/partials/completion-form.mustache`
- `src/main/resources/templates/partials/dialog.mustache`
- `src/main/resources/templates/partials/icons.mustache`
- `src/main/resources/templates/partials/theme-toggle.mustache`
- `src/main/resources/templates/partials/week-days.mustache`
- `src/test/java/kr/ac/unilife/UiPresentationTest.java`
- `src/test/js/confirm-dialog.test.cjs`
- `src/test/js/theme.test.cjs`
- `src/test/python/test_immutable_runtime.py`
- `docs/UI_DESIGN_SYSTEM.md`
- `docs/UI_VERIFICATION.md`


## 배경·글래스 후속 검증 (최신)

후속 작업은 [GLASS_BACKGROUND_VERIFICATION.md](GLASS_BACKGROUND_VERIFICATION.md)를 기준으로 한다.
Java는 58개로 늘었고, 이미지 위 명암의 자동 incomplete와 별도 근사 계산을 명확히 구분했다.
이 문서 앞부분의 70조합 기록은 배경 적용 이전 UI의 검증 이력이다.
