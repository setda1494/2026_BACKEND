# Campus 통합 고도화 결과 — 2026-11-13

**2026-11-14 사용자 승인으로 공개 도메인에 배포했다.** 배포 기록과 공개 검증은 [DEPLOYMENT_20261114.md](DEPLOYMENT_20261114.md) 참고. 아래는 배포 전 로컬 개발/검증 기록이다. 운영 DB `data/unilife`와 Tunnel/SMTP/KASI 설정을 보존했다.

| 영역 | 구현 및 확인 |
|---|---|
| 오늘 브리핑 | 오늘 개인 마감, 남은 수업, 진행 중 학사일정, 오늘 학습, 기한 도래 담당 팀 작업, 학교 지역 날씨. 기존 실제 데이터 서비스 재사용 |
| 시간표 | 기존 수업 중복 검사, 학습과 겹치는 수업 저장도 거부, 날짜별 09~21시 공강(15분 단위/30분 이상) |
| 학습계획 | 직접 생성/수정/완료/삭제, 과제 연결, 15~120분 × 1~8회 분할 자동 배정. 7일 내 마감 전 공강, 부족하면 전량 rollback, 기존 연결 중복 생성 방지. 원래 과제를 지워도 세션 보존 |
| 알림센터 | 마감/팀/학습/학사 유형 및 미확인 필터, 계정별 1~14일 예고, 유형 켜기/끄기, 기존 읽음 저장 유지 |
| 팀 협업 | 칸반(예정/진행/완료), 상태 변경, 작업 댓글, 최근 활동 100개, 현 팀원만 조회/변경. 공통 공강에서 개인 수업명/내용 미공개 |
| 개인화 | 10개 대시보드 패널 표시 설정을 계정별 DB 저장. 테마는 기존 브라우저 설정 유지 |
| 학사 변경 | 정상 수집 이후 추가/내용 변경만 이력화. 최초 수집·동일 내용·내부 식별자 변경은 알림 제외. 이전/이후와 출처, 현재 선택 학교 100개 기록 및 알림. 누락을 취소로 추정하지 않음 |
| 운영 안정성 | 기존 신뢰 계정 ID allowlist(기본 차단), DB/디스크/학사 실행 이력/공휴일 실패·캐시 점검, 오프라인 백업 무결성 도구 및 별도 H2 복구 검증 |

## 검증 근거

- `scripts/gradle.sh test -I scripts/preview.init.gradle bootJar`: **151개 성공**, 실패/오류/skip 0. `output/enhancement/release-build.log`, `test-summary.json`.
- 권한·CSRF, 타 계정 학습/캘린더 차단, 탈퇴 팀원 차단, 댓글 HTML 이스케이프, 완료/변경 기록, 선택 학교 이력, 사용자 설정 분리, 예고 일수, 중복 배정/공강 부족 전량 취소, 동시 동일 시간 저장 한 건만 성공 테스트.
- Python 백업 도구 테스트 **2개 성공**. 실제 격리 H2 아카이브 복사본을 읽기 전용으로 열어 사용자 2명/학습 3개 확인. `backup-tests.log`, `restore-result.txt`.
- 독립 읽기 전용 코드 리뷰에서 이메일 allowlist의 가입 선점 위험을 발견, 기존 계정 ID 기준으로 수정하고 리뷰 재확인. 공개 등록만으로 기존 관리자 ID를 얻을 수 없음.
- 전용 임시 브라우저에서 시연 로그인, 3회 자동 배정, 칸반 변경, 댓글 저장, 개인화 저장/새로고침 유지 확인.
- PC 1440×900 / 모바일 390×844 × light/dark × 10개 화면 = **40개 화면 검사**. 가로 넘침 0. 16개 스크린샷 중 PC 팀 보드·모바일 다크 학습 화면 등 직접 확인. 학습 3개가 FullCalendar API에서 +09:00 시작/종료로 표시, 새로고침 5회 로그인 유지, JS 오류 0. `browser-results.json`.
- 개인화 화면 axe 위반 0, 배경 대비 incomplete 1. 이미지 배경의 대비는 자동 판정에 한계가 있어 접근성 완전 준수를 주장하지 않는다.
- 새 브리핑의 공식 일정/날씨는 기존 검증된 서비스와 연결했으며 이번 격리 시연은 학교 미선택 상태, 수집 스케줄/메일 비활성. 변경 이력은 fake official provider로 검증; 새 외부 실제 변경 이벤트나 이메일/푸시를 발생시키지 않았다.

## 실행 환경과 보존

최종 격리 미리보기: `http://127.0.0.1:18372`, DB `data/enhancement-isolated-20261113`, PID/JAR SHA는 `output/enhancement/preview-info.json`. 시연 프로필의 고정 `data/demo` 설정 때문에 최초 미리보기는 기존 시연 DB로 시작했다(시연 계정 비밀번호 갱신 및 신규 테이블 추가). 이를 확인한 뒤 자체 프로세스를 종료하고 **명령행 datasource override**로 신규 격리 DB를 사용해 최종 검증했다. 운영 DB는 사용하지 않았다. `application-demo.properties`가 DB_URL 환경변수를 덮어쓰므로 다음 실행도 명령행 `--spring.datasource.url=...`를 사용한다.

작업 전 소스/문서 스냅샷 `output/enhancement/pre-change.tgz`. 저장소는 원래 전체 untracked 상태였으며 자동 commit/push는 하지 않았다. 기존 사용자 코드 삭제/전면 재작성 없음.

## 새 화면/요청

인증 GET: `/study-plan`, `/preferences`, `/academic-changes`, `/teams/{id}/availability`; 관리자 추가 확인 GET `/operations`.
POST+CSRF: `/study-plan`, `/study-plan/{id}`, `/study-plan/{id}/done`, `/study-plan/{id}/delete`, `/study-plan/generate`, `/preferences`, `/teams/{id}/tasks/{task}/status`, `/teams/{id}/tasks/{task}/comments`.
기존 `/api/calendar/events`는 `filter=study` 확장. 기존 `/notifications`는 `type=all|deadline|team|study|academic`, `unread=true` 확장. 새 유료 API나 라이브러리 의존성 없음.

## 남은 운영 단계

1. 공개 반영 승인 후 운영 DB의 정상 종료 백업, 기존 계정 ID 확인/관리자 설정, 새 JAR 교체 및 실사용 로그인 검증.
2. 공개 환경에서 다음 정상 학사 수집 이후 실제 변경 이력/알림을 확인(변경이 없으면 이력 0은 정상).
3. 운영자가 정한 보관·주기에 따른 자동 백업과 외부 장애 감시는 별도 설정. 이번에는 백업 도구와 복구 검증까지만 수행.
