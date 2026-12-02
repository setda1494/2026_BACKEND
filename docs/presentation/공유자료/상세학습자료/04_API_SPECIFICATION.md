> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 전체 HTTP 명세와 요청 응답 시퀀스

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## HTTP와 데이터 형식의 기초

메서드와 경로를 함께 구분한다. path 변수는 경로의 식별자, query는 물음표 뒤 조건, form은 HTML 폼 본문, JSON body는 구조화한 본문이다. Spring MVC는 @ModelAttribute·@RequestParam·@PathVariable·@RequestBody로 각각 받는다. 로그인 사용자 신원은 Principal에서 얻고 입력 userId를 그대로 소유자로 신뢰하지 않는다.

## 전체 목록의 범위

명시적 MVC 메서드·경로 72개와 Security 필터의 로그인·로그아웃 2개, 총 74개다. 정적 리소스·기본 /error·자동 HEAD/OPTIONS는 제외한다. JSON API만 74개라는 뜻이 아니다. 폼 등록·수정·삭제는 POST이며 존재하지 않는 REST PUT/DELETE 경로를 만들지 않는다.

세션 쿠키를 쓰며 POST는 CSRF 검증이 적용된다. 채팅 JSON 전송은 application/json과 X-CSRF-TOKEN, 나머지 폼은 application/x-www-form-urlencoded와 hidden CSRF를 사용한다. 응답 표는 정상 경로다. Validation·업무·접근 실패는 400/403/404, 요청 제한 429, 외부 의존 실패 502/503/504 등이며 로그인 실패는 302 /login?error다. 오류는 ErrorAdvice의 HTML이 될 수 있으므로 JSON 클라이언트는 content-type도 확인한다.

관련 테이블은 해당 업무·인증·공통 View에서 참조할 수 있는 데이터 범위다. 모든 경로에서 해당 표의 모든 테이블을 반드시 동일 쿼리로 읽거나 수정한다는 의미는 아니다.

## WeatherController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /weather | 지역 날씨 | 필요 | 없음 | 200 HTML | APP_USER, UNIVERSITY |

- `GET /weather` → [WeatherController.weather 12행](../../src/main/java/kr/ac/unilife/weather/WeatherController.java#L12)
## AuthController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /login | 로그인 화면 | 불필요 | 없음 | 200 HTML | 없음 |
| GET | /register | 회원가입 | 불필요 | 없음 | 200 HTML | APP_USER, UNIVERSITY |
| POST | /register | 회원가입 | 불필요 | email, password, name, universityId; CSRF 토큰 | 302 화면 이동 | APP_USER, UNIVERSITY |
| GET | /profile | 프로필 | 필요 | 없음 | 200 HTML | APP_USER, UNIVERSITY |
| POST | /profile | 프로필 | 필요 | name, universityId; CSRF 토큰 | 302 화면 이동 | APP_USER, UNIVERSITY |

- `GET /login` → [AuthController.login 18행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L18)
- `GET /register` → [AuthController.register 19행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L19)
- `POST /register` → [AuthController.register 20행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L20)
- `GET /profile` → [AuthController.profile 23행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L23)
- `POST /profile` → [AuthController.profile 24행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L24)
## CalendarController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /calendar | 통합 캘린더 | 필요 | month YYYY-MM, filter | 200 HTML | APP_USER, COURSE, WORK_ITEM, TEAM, TEAM_MEMBER, TEAM_TASK, STUDY_SESSION, UNIVERSITY, UNIVERSITY_CALENDAR_SOURCE, ACADEMIC_EVENT, HOLIDAY_YEAR_CACHE |
| GET | /api/calendar/events | 이벤트 피드 | 필요 | start, end, filter 최대93일 | 200 JSON 이벤트 배열: id, title, start, end, allDay, url, extendedProps | APP_USER, COURSE, WORK_ITEM, TEAM, TEAM_MEMBER, TEAM_TASK, STUDY_SESSION, UNIVERSITY, UNIVERSITY_CALENDAR_SOURCE, ACADEMIC_EVENT, HOLIDAY_YEAR_CACHE |

- `GET /calendar` → [CalendarController.calendar 17행](../../src/main/java/kr/ac/unilife/web/CalendarController.java#L17)
- `GET /api/calendar/events` → [CalendarController.events 29행](../../src/main/java/kr/ac/unilife/web/CalendarController.java#L29)
## ChatController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /teams/{id}/chat | 화면 조회 | 필요 · 팀 소속 | path id | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, CHAT_MESSAGE |
| GET | /teams/{id}/messages | 목록 조회 | 필요 · 팀 소속 | path id; after 또는 before | 200 JSON: id, body, senderName, mine, sentAt, timeLabel 배열 | APP_USER, TEAM, TEAM_MEMBER, CHAT_MESSAGE |
| POST | /teams/{id}/messages | 채팅 전송 | 필요 · 팀 소속 | body; path id; CSRF 토큰 | 201 JSON: id, body, senderName, mine, sentAt, timeLabel | APP_USER, TEAM, TEAM_MEMBER, CHAT_MESSAGE |
| POST | /teams/{id}/chat | 채팅 폼 전송 | 필요 · 팀 소속 | body; path id; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, CHAT_MESSAGE |
| GET | /teams/{id}/events | 이벤트 피드 | 필요 · 팀 소속 | path id; after, Last-Event-ID 헤더 | 200 SSE text/event-stream | APP_USER, TEAM, TEAM_MEMBER, CHAT_MESSAGE |

- `GET /teams/{id}/chat` → [ChatController.page 24행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L24)
- `GET /teams/{id}/messages` → [ChatController.list 28행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L28)
- `POST /teams/{id}/messages` → [ChatController.send 29행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L29)
- `POST /teams/{id}/chat` → [ChatController.sendForm 30행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L30)
- `GET /teams/{id}/events` → [ChatController.events 31행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L31)
## DashboardController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | / | 통합 대시보드 | 필요 | 없음 | 200 HTML | APP_USER, COURSE, WORK_ITEM, TEAM, TEAM_MEMBER, TEAM_TASK, STUDY_SESSION, UNIVERSITY, UNIVERSITY_CALENDAR_SOURCE, ACADEMIC_EVENT, HOLIDAY_YEAR_CACHE, USER_PREFERENCES |

- `GET /` → [DashboardController.dashboard 21행](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L21)
## EnhancementController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /study-plan | 학습계획 및 공강 | 필요 | edit, date | 200 HTML | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| POST | /study-plan | 등록 | 필요 | title, startsAt, endsAt, itemId; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| POST | /study-plan/{id} | 수정 | 필요 | path id; title, startsAt, endsAt, itemId; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| POST | /study-plan/{id}/done | 완료 상태 변경 | 필요 | path id; done 기본 true; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| POST | /study-plan/{id}/delete | 삭제 | 필요 | path id; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| POST | /study-plan/generate | 자동 생성 | 필요 | itemId, minutes 15~120, parts 1~8; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |
| GET | /preferences | 화면 및 알림 개인화 | 필요 | 없음 | 200 HTML | APP_USER, USER_PREFERENCES |
| POST | /preferences | 화면 및 알림 개인화 | 필요 | leadDays 1~14, widgets, deadlineNotices, teamNotices, studyNotices, academicNotices; CSRF 토큰 | 302 화면 이동 | APP_USER, USER_PREFERENCES |
| GET | /academic-changes | 학사일정 변경 이력 | 필요 | 없음 | 200 HTML | APP_USER, ACADEMIC_CHANGE |
| POST | /teams/{id}/tasks/{task}/status | 작업 상태 변경 | 필요 · 팀 소속 | status; path id; path task; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |
| POST | /teams/{id}/tasks/{task}/comments | 작업 댓글 | 필요 · 팀 소속 | body; path id; path task; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |
| GET | /teams/{id}/availability | 팀 공통 공강 | 필요 · 팀 소속 | path id; date | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, COURSE, STUDY_SESSION |
| GET | /operations | 운영 상태 | 지정 관리자 | 없음 | 200 HTML | APP_USER, UNIVERSITY, UNIVERSITY_CALENDAR_SOURCE, CALENDAR_SYNC_RUN, HOLIDAY_YEAR_CACHE |

- `GET /study-plan` → [EnhancementController.plan 17행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L17)
- `POST /study-plan` → [EnhancementController.create 18행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L18)
- `POST /study-plan/{id}` → [EnhancementController.update 19행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L19)
- `POST /study-plan/{id}/done` → [EnhancementController.done 20행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L20)
- `POST /study-plan/{id}/delete` → [EnhancementController.delete 21행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L21)
- `POST /study-plan/generate` → [EnhancementController.generate 22행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L22)
- `GET /preferences` → [EnhancementController.preferences 23행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L23)
- `POST /preferences` → [EnhancementController.preferences 24행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L24)
- `GET /academic-changes` → [EnhancementController.changes 25행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L25)
- `POST /teams/{id}/tasks/{task}/status` → [EnhancementController.status 28행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L28)
- `POST /teams/{id}/tasks/{task}/comments` → [EnhancementController.comment 29행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L29)
- `GET /teams/{id}/availability` → [EnhancementController.availability 30행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L30)
- `GET /operations` → [EnhancementController.operations 31행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L31)
## NotificationController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /notifications | 목록 조회 | 필요 | type, unread | 200 HTML | APP_USER, WORK_ITEM, TEAM_TASK, TEAM_MEMBER, NOTIFICATION_RECEIPT, USER_PREFERENCES, STUDY_SESSION, ACADEMIC_CHANGE |
| GET | /notifications/feed | 알림 JSON | 필요 | 없음 | 200 JSON: unread, notifications[] | APP_USER, WORK_ITEM, TEAM_TASK, TEAM_MEMBER, NOTIFICATION_RECEIPT, USER_PREFERENCES, STUDY_SESSION, ACADEMIC_CHANGE |
| POST | /notifications/read | 알림 읽음 | 필요 | key; CSRF 토큰 | 302 화면 이동 | APP_USER, WORK_ITEM, TEAM_TASK, TEAM_MEMBER, NOTIFICATION_RECEIPT, USER_PREFERENCES, STUDY_SESSION, ACADEMIC_CHANGE |
| POST | /notifications/read-all | 전체 알림 읽음 | 필요 | CSRF 토큰 | 302 화면 이동 | APP_USER, WORK_ITEM, TEAM_TASK, TEAM_MEMBER, NOTIFICATION_RECEIPT, USER_PREFERENCES, STUDY_SESSION, ACADEMIC_CHANGE |

- `GET /notifications` → [NotificationController.list 17행](../../src/main/java/kr/ac/unilife/web/NotificationController.java#L17)
- `GET /notifications/feed` → [NotificationController.feed 18행](../../src/main/java/kr/ac/unilife/web/NotificationController.java#L18)
- `POST /notifications/read` → [NotificationController.read 19행](../../src/main/java/kr/ac/unilife/web/NotificationController.java#L19)
- `POST /notifications/read-all` → [NotificationController.all 20행](../../src/main/java/kr/ac/unilife/web/NotificationController.java#L20)
## PlannerController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /courses | 시간표 | 필요 | 없음 | 200 HTML | APP_USER, COURSE |
| GET | /courses/new | 수업 등록 폼 | 필요 | 없음 | 200 HTML | APP_USER, COURSE |
| GET | /courses/{id}/edit | 수업 수정 폼 | 필요 | path id | 200 HTML | APP_USER, COURSE |
| POST | /courses | 수업 등록 | 필요 | title, dayOfWeek, startsAt, endsAt, location; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE |
| POST | /courses/{id} | 수업 수정 | 필요 | title, dayOfWeek, startsAt, endsAt, location; path id; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE |
| POST | /courses/{id}/delete | 수업 삭제 | 필요 | path id; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM |
| GET | /items | 개인 일정 목록 | 필요 | kind | 200 HTML | APP_USER, COURSE, WORK_ITEM |
| GET | /items/new | 일정 등록 폼 | 필요 | kind, date | 200 HTML | APP_USER, COURSE, WORK_ITEM |
| GET | /items/{id}/edit | 일정 수정 폼 | 필요 | path id | 200 HTML | APP_USER, COURSE, WORK_ITEM |
| POST | /items | 일정 등록 | 필요 | kind, title, dueAt, priority, status, courseId, notes; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM |
| POST | /items/{id} | 일정 수정 | 필요 | kind, title, dueAt, priority, status, courseId, notes; path id; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM |
| POST | /items/{id}/delete | 일정 삭제 | 필요 | path id; CSRF 토큰 | 302 화면 이동 | APP_USER, COURSE, WORK_ITEM, STUDY_SESSION |

- `GET /courses` → [PlannerController.courses 16행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L16)
- `GET /courses/new` → [PlannerController.newCourse 28행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L28)
- `GET /courses/{id}/edit` → [PlannerController.editCourse 29행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L29)
- `POST /courses` → [PlannerController.createCourse 34행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L34)
- `POST /courses/{id}` → [PlannerController.updateCourse 35행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L35)
- `POST /courses/{id}/delete` → [PlannerController.deleteCourse 36행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L36)
- `GET /items` → [PlannerController.items 37행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L37)
- `GET /items/new` → [PlannerController.newItem 44행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L44)
- `GET /items/{id}/edit` → [PlannerController.editItem 53행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L53)
- `POST /items` → [PlannerController.createItem 62행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L62)
- `POST /items/{id}` → [PlannerController.updateItem 63행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L63)
- `POST /items/{id}/delete` → [PlannerController.deleteItem 64행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L64)
## RecommendationController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /recommendations | 화면 조회 | 필요 | 없음 | 200 HTML | APP_USER, COURSE, WORK_ITEM |
| POST | /recommendations | 자동 생성 | 필요 | CSRF 토큰 | 200 HTML 추천 또는 실패 안내 | APP_USER, COURSE, WORK_ITEM |

- `GET /recommendations` → [RecommendationController.page 13행](../../src/main/java/kr/ac/unilife/web/RecommendationController.java#L13)
- `POST /recommendations` → [RecommendationController.generate 14행](../../src/main/java/kr/ac/unilife/web/RecommendationController.java#L14)
## RecoveryController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /profile/recovery | 복구 설정 | 필요 | 없음 | 200 HTML | APP_USER, ACCOUNT_RECOVERY |
| POST | /profile/recovery | 복구 코드 발급 | 필요 | currentPassword; CSRF 토큰 | 200 HTML 결과 | APP_USER, ACCOUNT_RECOVERY |
| GET | /account/find-email | 이메일 찾기 | 불필요 | 없음 | 200 HTML | 없음 |
| POST | /account/find-email | 이메일 찾기 | 불필요 | code; CSRF 토큰 | 200 HTML 결과 | APP_USER, ACCOUNT_RECOVERY |
| GET | /account/forgot-password | 비밀번호 재설정 요청 | 불필요 | 없음 | 200 HTML | 없음 |
| POST | /account/forgot-password | 비밀번호 재설정 요청 | 불필요 | email; CSRF 토큰 | 200 HTML 결과 | APP_USER, ACCOUNT_RECOVERY |
| GET | /account/reset | 토큰으로 비밀번호 재설정 | 불필요 | 브라우저 fragment #token 선택값 HTTP 전송 아님 | 200 HTML | 없음 |
| POST | /account/reset | 토큰으로 비밀번호 재설정 | 불필요 | token, password, confirmPassword; CSRF 토큰 | 302 화면 이동 | APP_USER, ACCOUNT_RECOVERY |
| GET | /account/reset-with-code | 복구 코드로 재설정 | 불필요 | 없음 | 200 HTML | 없음 |
| POST | /account/reset-with-code | 복구 코드로 재설정 | 불필요 | code, password, confirmPassword; CSRF 토큰 | 302 화면 이동 | APP_USER, ACCOUNT_RECOVERY |

- `GET /profile/recovery` → [RecoveryController.settings 25행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L25)
- `POST /profile/recovery` → [RecoveryController.issue 26행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L26)
- `GET /account/find-email` → [RecoveryController.find 27행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L27)
- `POST /account/find-email` → [RecoveryController.find 28행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L28)
- `GET /account/forgot-password` → [RecoveryController.forgot 29행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L29)
- `POST /account/forgot-password` → [RecoveryController.forgot 30행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L30)
- `GET /account/reset` → [RecoveryController.reset 33행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L33)
- `POST /account/reset` → [RecoveryController.reset 34행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L34)
- `GET /account/reset-with-code` → [RecoveryController.resetCode 35행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L35)
- `POST /account/reset-with-code` → [RecoveryController.resetCode 36행](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L36)
## SourceController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /source | 배포 소스 조회 | 필요 | q, file | 200 HTML | 없음 |

- `GET /source` → [SourceController.source 18행](../../src/main/java/kr/ac/unilife/web/SourceController.java#L18)
## TeamController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /teams | 목록 조회 | 필요 | 없음 | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| GET | /teams/new | 팀 생성 폼 | 필요 | 없음 | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams | 등록 | 필요 | name, deadline, description; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams/join | 팀 참가 | 필요 | code; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| GET | /teams/{id} | 팀 상세 | 필요 · 팀 소속 | path id | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| GET | /teams/{id}/edit | 팀 수정 폼 | 필요·팀장 | path id | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams/{id} | 수정 | 필요·팀장 | name, deadline, description; path id; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams/{id}/delete | 삭제 | 필요·팀장 | path id; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY, CHAT_MESSAGE |
| POST | /teams/{id}/leave | 팀 탈퇴 | 필요 · 팀 소속 | path id; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams/{id}/members/{userId}/remove | 팀원 제거 | 필요·팀장 | path id; path userId; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| GET | /teams/{id}/tasks/new | 팀 작업 등록 폼 | 필요 · 팀 소속 | path id | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |
| GET | /teams/{id}/tasks/{taskId}/edit | 팀 작업 수정 폼 | 필요 · 팀 소속 | path id; path taskId | 200 HTML | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |
| POST | /teams/{id}/tasks | 팀 작업 등록 | 필요 · 팀 소속 | title, dueDate, priority, status, assigneeId; path id; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK |
| POST | /teams/{id}/tasks/{taskId} | 팀 작업 수정 | 필요 · 팀 소속 | title, dueDate, priority, status, assigneeId; path id; path taskId; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |
| POST | /teams/{id}/tasks/{taskId}/delete | 팀 작업 삭제 | 필요 · 팀 소속 | path id; path taskId; CSRF 토큰 | 302 화면 이동 | APP_USER, TEAM, TEAM_MEMBER, TEAM_TASK, TEAM_ACTIVITY |

- `GET /teams` → [TeamController.list 18행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L18)
- `GET /teams/new` → [TeamController.createForm 19행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L19)
- `POST /teams` → [TeamController.create 20행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L20)
- `POST /teams/join` → [TeamController.join 21행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L21)
- `GET /teams/{id}` → [TeamController.detail 22행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L22)
- `GET /teams/{id}/edit` → [TeamController.edit 25행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L25)
- `POST /teams/{id}` → [TeamController.update 30행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L30)
- `POST /teams/{id}/delete` → [TeamController.delete 31행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L31)
- `POST /teams/{id}/leave` → [TeamController.leave 32행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L32)
- `POST /teams/{id}/members/{userId}/remove` → [TeamController.remove 33행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L33)
- `GET /teams/{id}/tasks/new` → [TeamController.newTask 34행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L34)
- `GET /teams/{id}/tasks/{taskId}/edit` → [TeamController.editTask 35행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L35)
- `POST /teams/{id}/tasks` → [TeamController.createTask 44행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L44)
- `POST /teams/{id}/tasks/{taskId}` → [TeamController.updateTask 45행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L45)
- `POST /teams/{id}/tasks/{taskId}/delete` → [TeamController.deleteTask 46행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L46)
## UniversityCatalogController

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /api/universities | 대학 검색 | 불필요 | q, region, schoolType | 200 JSON 배열: id, name, campusName, region, calendarSupportStatus, schoolType | UNIVERSITY |

- `GET /api/universities` → [UniversityCatalogController.search 11행](../../src/main/java/kr/ac/unilife/web/UniversityCatalogController.java#L11)
## SecurityConfig

| HTTP | Endpoint | 기능 | 인증·인가 | 요청 | 정상 응답 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| POST | /login | 로그인 처리 | 불필요 | username 이메일, password; CSRF 토큰 | 302 화면 이동 | APP_USER |
| POST | /logout | 로그아웃 처리 | 필요 | CSRF 토큰 | 302 화면 이동 | 없음 |

- `POST /login` → [SecurityConfig.security 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26)
- `POST /logout` → [SecurityConfig.security 31행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L31)

## HTML 폼 요청과 응답 흐름

```mermaid
sequenceDiagram
 participant B as 브라우저
 participant F as Security 필터
 participant C as PlannerController
 participant S as PlannerService
 participant R as ItemRepository
 participant D as H2
 B->>F: POST /items 폼과 CSRF 세션
 F->>C: 인증 및 CSRF 통과
 C->>C: ItemForm 검증
 C->>S: saveItem 현재 사용자
 S->>S: 소유권 및 수업 검증
 S->>R: save Entity
 R->>D: INSERT 또는 UPDATE
 D-->>S: 영속성 결과
 S-->>C: 완료
 C-->>B: 302 종류별 목록
 B->>C: GET /items
 C-->>B: Mustache HTML
```

## JSON 요청과 응답 흐름

```mermaid
sequenceDiagram
 participant J as calendar.js
 participant F as Security 필터
 participant C as CalendarController
 participant S as IntegratedCalendarService
 participant R as 여러 Repository
 J->>F: GET /api/calendar/events start end filter
 F->>C: 인증 통과
 C->>C: 기간 최대 93일과 필터 검사
 C->>S: feed 사용자와 범위
 S->>R: 본인 소속팀 학교 캐시 조회
 R-->>S: Entity 목록
 S->>S: KST 및 end exclusive 변환
 S-->>C: View Map 목록
 C-->>J: 200 JSON no-store
 J->>J: 상태와 content-type 확인 후 렌더
```

## 로그인 시퀀스

```mermaid
sequenceDiagram
 participant B as 브라우저
 participant S as Spring Security
 participant U as UserDetailsService
 participant R as UserRepository
 participant D as H2
 B->>S: POST /login username password CSRF
 S->>U: 사용자 조회 이메일 정규화
 U->>R: findByEmail
 R->>D: APP_USER 조회
 D-->>U: 계정 Entity
 U-->>S: AccountPrincipal
 S->>S: 프레임워크 BCrypt 비교
 alt 인증 성공
 S->>S: 인증 세션과 자격 버전 기록
 S-->>B: 302 /
 else 인증 실패
 S-->>B: 302 /login?error
 end
 B->>S: 후속 요청 세션 쿠키
 S->>S: CredentialVersionFilter 검사
```

필터 내부 BCrypt 호출 코드는 프레임워크 동작이며 프로젝트가 직접 구현한 비교 함수로 표시하지 않는다. 생성·변경 폼의 정확한 필드 형식은 Forms.java와 RecoveryController·StudyPlanService·PreferencesService의 record를 같이 읽는다.

[Forms.java 24행](../../src/main/java/kr/ac/unilife/web/Forms.java#L24) / [SecurityConfig.java 26행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L26) / [calendar.js 54행](../../src/main/resources/static/js/calendar.js#L54)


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
