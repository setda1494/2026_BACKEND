# 대학생활 통합 관리 플랫폼

로그인 후 **함께 쓰는 도구 → 사이트 코드**에서 현재 배포 소스203개를 검색·열람할 수 있다. 실제 비밀키·DB·로그는 포함하지 않으며 읽기 전용이다. [범위와 검증](docs/SOURCE_VIEWER.md).

최신 공개 로그인·달력·정기 배치 점검 및 favicon 세션 문제 수정은 [공개 검증 기록](docs/PUBLIC_LOGIN_SCHEDULER_VERIFICATION.md)을 따른다. 실제 공개16조합과 분리된 실제 cron 발화 검증을 완료했으며 운영 다음 정시 실행 관찰은 남아 있다.

대학생 2인 팀을 위한 Spring Boot + Mustache 풀스택 MVP. 시간표, 과제, 시험, 학사 일정,
개인 할 일, 팀 프로젝트를 한 사이트에서 관리합니다. 기본 개인 관리는 외부 API 없이 동작하며, 공식 학사일정과 한국 지역 날씨는 무료 외부 데이터를 사용합니다.

## 바로 실행

```sh
cd ~/Projects/university-life-platform
./scripts/gradle.sh bootRun
```

브라우저에서 [http://localhost:8080](http://localhost:8080)을 열고 회원가입합니다. 종료는 Ctrl+C.
Java 21과 Gradle Wrapper를 사용합니다. 현재 Mac에는 프로젝트 전용 Java 21이 `.tools/`에 준비되어 있습니다.
다른 Apple Silicon Mac에서는 `./scripts/setup-tools.sh`로 **이 폴더 안에만** JDK를 준비할 수 있습니다.
이미 Java 21이 있다면 `JAVA_HOME`을 지정해 사용합니다. 시스템 설정, Docker, 기존 DB를 변경하지 않습니다.
처음 실행할 때 Gradle과 공개 Maven 의존성을 다운로드하므로 인터넷 연결이 필요합니다.

## 시연용 샘플

```sh
./scripts/run-demo.sh
```

터미널에서 10자 이상 비밀번호를 입력합니다. 두 계정 모두 입력한 비밀번호로 로그인합니다.

- 팀장: `demo.owner@example.com`
- 팀원: `demo.member@example.com`

샘플 시간표 4개, 일정 7개, 2인 팀과 작업 3개가 생성됩니다. 날짜는 첫 실행일 기준입니다.
`demo` 프로필은 `data/demo` 전용 DB를 사용하고, 다시 시작할 때 두 시연 계정의 비밀번호만 갱신합니다.
기존 시연 데이터는 유지합니다. 비밀번호는 코드·설정·Git에 저장하지 않습니다.
일반 프로필의 신규 가입 계정이나 `data/unilife` DB에는 적용되지 않습니다.

## 검증과 JAR

```sh
./scripts/gradle.sh --init-script scripts/preview.init.gradle test bootJar
```

채팅 JavaScript 회귀 검증(개발용 Node.js): `node --test src/test/js/chat.test.cjs`.
실행 서버 HTTP·SSE 검증: `python3 scripts/late-feature-smoke.py --url http://127.0.0.1:8080`.
로컬 AI 실제 생성까지 검증하려면 `--ai`를 추가합니다(검증용 가상 계정/팀/일정을 생성).

JUnit 보고서: `build/reports/tests/test/index.html`. 실행 JAR: `build/libs/university-life-platform-0.1.0.jar`.
표준 Java 환경에서는 `java -jar build/libs/university-life-platform-0.1.0.jar`로 실행할 수 있습니다.
표준 Gradle 명령은 `./gradlew test`이며, 현재 Mac의 로컬 JDK 선택은 `scripts/gradle.sh`가 돕습니다.

## 구현 기능

- 회원가입, 이메일 로그인, 로그아웃, BCrypt 암호화, 프로필 이름 수정
- 요일별 시간표와 수업 CRUD, 시간 중복 검증
- 과제·개인 할 일·시험·학사 일정 CRUD, 마감/우선순위/상태/수업 연결
- 팀 생성·코드 참가·정보 수정·삭제, 팀장 멤버 제거, 팀원 탈퇴
- 팀 작업 CRUD, 현재 팀원에게 담당 배정, 진행률, 탈퇴 시 미배정 전환
- 오늘 수업, 미완료 일정, 3일 내 마감/기한 경과, 참여 팀 대시보드
- 마감·팀 작업 배정 알림, 사용자별 읽음과 모두 읽음, 미확인 배지
- 팀원 전용 실시간 채팅(SSE), 메시지 저장·이전 대화 조회·탈퇴/로그아웃 시 연결 차단
- 로컬 Ollama qwen3:8b 기반 AI 학습 추천, 최소 일정 정보만 사용하고 외부 AI 전환 없음
- 개인 소유권·팀 소속·팀장 권한, CSRF, 서버 입력 검증, HTML 이스케이프, 반응형 화면

## 설정과 한계

기본 바인딩은 `127.0.0.1`, 포트는 `8080`입니다. 다른 로컬 포트는 `PORT=8081 ./scripts/gradle.sh bootRun`.
일정은 기본 `Asia/Seoul` 기준이고 `APP_ZONE`으로 바꿀 수 있습니다. 인증 세션은 재시작하면 종료됩니다.
개발 DB는 파일 H2(`data/unilife`), 테스트는 격리된 메모리 H2입니다. DB·도구·로그·빌드·화면 증거는 Git 제외.
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 환경변수로 DB 연결을 지정할 수 있습니다.
비밀번호·실제 개인정보·환경변수 파일을 저장소에 추가하지 마세요.

이 MVP는 로컬 시연용입니다. MySQL 전환·스키마 마이그레이션, 이메일 검증,
학기와 반복 일정 예외, 페이지 검색·페이지네이션, 팀장 위임, 운영 배포는 미구현입니다.
알림·팀 채팅·로컬 AI 추천은 추가 구현되었습니다. 이메일/SMS/브라우저 푸시 알림은 포함하지 않습니다. 팀 쓰기는 부모 팀 행 잠금으로 멤버 변경/담당 배정 경쟁을 직렬화합니다.
이외 동시 수정의 덮어쓰기 방지와 대규모 데이터 성능 검증은 후속 과제입니다.

## 개발 문서

[요구사항](docs/REQUIREMENTS.md) · [구조](docs/ARCHITECTURE.md) · [ERD](docs/ERD.md) ·
[경로와 폼](docs/API.md) · [화면](docs/SCREENS.md) · [역할 분담](docs/TEAM_TASKS.md) ·
[개발 계획](docs/DEVELOPMENT_PLAN.md) · [진행 기록](docs/PROGRESS.md) · [인수인계](docs/HANDOFF.md) ·
[발표 시연](docs/DEMO.md)

Git은 `main`을 안정 브랜치로 두고 `feature/*`에서 개발해 상대 팀원 리뷰 후 병합합니다.
GitHub 업로드용 저장소명은 `2026_BACKEND`이며 기본 브랜치는 `main`입니다. 운영 데이터와 비공개 실행 설정은 포함하지 않습니다.

## 로컬 AI와 후순위 기능

로그인 후 **알림**, **AI 학습 추천** 메뉴, 팀 상세의 **팀 실시간 채팅** 버튼을 사용하세요.
AI 추천에는 이미 실행 중인 로컬 Ollama와 설치된 `qwen3:8b`가 필요합니다. 이 프로젝트는
Ollama 설치/실행 설정, 모델 다운로드, 기존 서비스 설정을 변경하지 않습니다.
`app.ai.url`은 루프백 HTTP만 허용하고, 모델은 `qwen3:8b`만 허용합니다.
클라우드 AI·OpenAI API·유료 API·API 키를 사용하지 않습니다.
서버에서 생성 버튼을 눌렀을 때만 개인 미완료 일정 최대 15개의 제목/종류/마감/우선순위를 전달합니다.
이름·이메일·메모·다른 사용자의 일정은 보내지 않습니다. 추천은 읽기 전용이며 실행되지 않습니다.
기본 동시 생성 1개, 사용자당 30초 간격, 90초 타임아웃입니다. 모델 응답 형식/ID/시간을 검사하고,
불완전하거나 잘못된 결과는 오류로 안내합니다. 모델 가용성과 매 생성의 유효성은 보장되지 않습니다.

채팅은 팀원 모두 송신/조회 가능하며 DB에 저장됩니다. 최근 50개와 이전 메시지 50개 단위 조회,
약 1초 간격 SSE 전달, 자동 재연결을 제공합니다. 팀 삭제 시 대화도 삭제됩니다.
사이트 내 알림은 일정과 현재 작업 배정을 기준으로 계산하며 읽음 기록을 저장합니다.
미확인 배지는 페이지 이동 또는 활성 페이지에서 30초 간격으로 갱신됩니다.

비밀번호/이메일 찾기에 타사 웹사이트 로그인은 필수가 아닙니다. 비밀번호 재설정에는
등록된 수신자에게 단기 일회용 링크를 보내는 메일 발송 연결(SMTP 등)이 필요합니다.
이메일 찾기는 프로필에서 발급받은 복구 코드로 확인합니다. 이름만으로 이메일을 공개하지 않습니다.
비밀번호 찾기는 복구 코드와 선택 설정하는 Gmail SMTP 재설정 메일을 지원합니다.

## 계정 찾기와 외부 도메인

로그인 화면의 **이메일 찾기 / 비밀번호 찾기**를 이용하세요.
메일 없이도 로그인한 뒤 **프로필 → 계정 복구 설정**에서 현재 비밀번호를 확인하고 코드를 발급받으면,
이메일 확인과 비밀번호 재설정이 가능합니다. 코드는 발급 시 한 번 표시하며 비밀번호 관리자에 보관하세요.
기존 계정도 미리 코드를 발급해야 합니다. 재설정/재발급 후 이전 코드는 무효화됩니다.
이메일 재설정 링크는 10분/일회용이며 비밀번호 변경 후 모든 기존 로그인과 채팅 세션을 무효화합니다.

사용자 선택 외부 주소: **https://campus.setda1494.dev** (Cloudflare Tunnel 등록/토큰 설정 후 연결).
현재 로컬 8080 서버는 일반 프로필로 실행하며, SMTP/Cloudflare 비밀정보는 아직 입력되지 않았습니다.
실제 Gmail 발송·외부 접속은 아래 사용자 설정 후 확인해야 합니다.

- [Gmail 무료 SMTP와 복구 코드 설정](docs/ACCOUNT_RECOVERY_SETUP.md)
- [Cloudflare 도메인과 Tunnel 등록값](docs/EXTERNAL_ACCESS.md)
- [계정 복구 구현·검증](docs/ACCOUNT_RECOVERY_VERIFICATION.md)

```sh
# 비밀번호/토큰은 채팅이나 명령 인자로 보내지 않고 터미널에서 숨김 입력
python3 scripts/configure-access.py --mail
python3 scripts/configure-access.py --tunnel
# 도메인/Tunnel 설정 후 실행 (터미널 두 개)
python3 scripts/run-configured.py --public --restart
python3 scripts/run-tunnel.py
```

`.runtime/`는 Git 제외이고, 설정 파일 0600/폴더 0700입니다. 시스템 서비스·자동 시작을 등록하지 않습니다.
계정 복구는 외부 서비스 키 없이 코드로 사용 가능하며 Gmail SMTP는 추가 유료 API 없이 계정 발송 한도 내 사용합니다.
Cloudflare Tunnel은 이 앱의 `campus` 호스트만 등록하고 기존 SETDA 루트/다른 호스트는 유지합니다.


## 전국 대학·공식 학사일정·한국 지역 날씨 (2026-11-09)

- 전국 공식2025목록442캠퍼스 검색·가입/프로필 학교 선택. 학교별 연동 지원 상태 표시.
- 동양미래대·연세대 공식 학사일정 Provider, 학교별 공유 캐시·동기화 이력, 매일04:00 KST 배치.
- `/calendar`: 공식 일정/개인/수업/과제/시험/팀을 월별 필터로 통합.
- `/weather` 및 대시보드: 선택 학교 시도의 대표지역 오늘·7일 예보. 무료 Open-Meteo 비상업용 API, 인증키 불필요.
- 기상청 직접 API 또는 기상청 단일 모델이 아니다. 정확한 캠퍼스 좌표 대신 대표지역임을 표시한다.
- 2026-11-10 사용자 승인으로 공개 도메인에 반영했다. 기존 사용자는 로그인 후 설정에서 학교를 선택한다.

[학사일정 구조·실행·확장](docs/UNIVERSITY_CALENDAR.md), [공식 출처 검증](docs/UNIVERSITY_SOURCES.md),
[날씨 제공 범위·조건](docs/WEATHER.md), [통합 검증](docs/UNIVERSITY_CALENDAR_VERIFICATION.md)을 참고한다.

서울대·고려서울 공식 학사일정 추가분은 로컬 검증 후2026-11-10 07:19 KST에 공개 반영했다. 최신 범위와 결과는 [추가 연동 검증](docs/SNU_KOREA_VERIFICATION.md)을 참고한다.

2026-11-10 후속 API 통합: 대학 유형/지역 필터, FullCalendar 무료 UI, 통합 일정 JSON, 특일정보 연간 캐시를 로컬 구현·검증했다. 후속 키 입력 후 실제 특일정보 수집도 VERIFIED이며 별도 preview는 Mock OFF로 실행한다. 이 후속 통합은 사용자 승인 후2026-11-10 08:07 KST 공개 반영했다. [계획](docs/API_INTEGRATION_PLAN.md), [현황](docs/API_STATUS.md), [실행 검증](docs/API_INTEGRATION_VERIFICATION.md)을 참고한다.
