# MVC 경로와 폼

기본 화면은 서버 렌더링 HTML과 POST 후 리다이렉트(PRG)를 사용한다. 학교 검색·통합 캘린더·채팅·알림에는 JSON API/SSE를 함께 제공한다. 최신 경로/권한/실제 연결 상태는 [API_STATUS.md](API_STATUS.md)를 따른다.
GET은 조회, 모든 POST는 CSRF hidden input 필요. 인증되지 않은 보호 경로는 `/login`으로 이동한다.
정상 생성/수정/삭제는 302, 잘못된 입력은 400, 팀장 권한 부족은 403,
다른 사용자 리소스/미소속 팀/없는 ID는 404. CSRF 실패는 403.

| 경로 | GET | POST와 입력 |
|---|---|---|
| `/register` | 가입 화면 | email, name, password(10자 이상/UTF-8 72바이트 이하) |
| `/login` | 로그인 화면 | username(이메일), password; Security 필터 처리 |
| `/logout` | 없음 | 로그아웃 |
| `/profile` | 프로필 | name |
| `/` | 대시보드 | 없음 |
| `/courses` | 시간표·목록 | title, dayOfWeek(1=월…7=일), startsAt(HH:mm), endsAt, location |
| `/courses/new` | 등록 폼 | 없음 |
| `/courses/{id}/edit` | 수정 폼 | 없음 |
| `/courses/{id}` | 없음 | 등록과 동일 |
| `/courses/{id}/delete` | 없음 | 삭제, 연결된 일정 보존 |
| `/items?kind=…` | 종류별 목록 (생략 시 전체) | kind, title, dueAt(yyyy-MM-ddTHH:mm), priority, status, courseId(선택), notes |
| `/items/new?kind=…` | 등록 폼 | 없음 |
| `/items/{id}/edit` | 수정 폼 | 없음 |
| `/items/{id}` | 없음 | 등록과 동일 |
| `/items/{id}/delete` | 없음 | 삭제 |
| `/teams` | 소속 팀 목록·참가 폼 | name, deadline(yyyy-MM-dd), description |
| `/teams/new` | 팀 생성 폼 | 없음 |
| `/teams/join` | 없음 | code; 이미 소속이면 재사용, 중복 행 생성 안 함 |
| `/teams/{id}` | 소속 팀 상세 | 팀장: name, deadline, description 수정 |
| `/teams/{id}/edit` | 팀장 수정 폼 | 없음 |
| `/teams/{id}/delete` | 없음 | 팀장: 팀·작업·소속 삭제 |
| `/teams/{id}/leave` | 없음 | 일반 팀원 탈퇴, 담당 해제 |
| `/teams/{id}/members/{userId}/remove` | 없음 | 팀장: 일반 팀원 제거, 담당 해제 |
| `/teams/{id}/tasks/new` | 팀 작업 폼 | 없음 |
| `/teams/{id}/tasks` | 없음 | title, dueDate(yyyy-MM-dd), priority, status, assigneeId(선택) |
| `/teams/{id}/tasks/{taskId}/edit` | 작업 수정 폼 | 없음 |
| `/teams/{id}/tasks/{taskId}` | 없음 | 작업 등록과 동일 |
| `/teams/{id}/tasks/{taskId}/delete` | 없음 | 작업 삭제 |

kind: `ASSIGNMENT`, `TODO`, `EXAM`, `EVENT`.
priority: `HIGH`, `NORMAL`, `LOW`. status: `PLANNED`, `IN_PROGRESS`, `DONE`.
제목·팀명·강의실 최대 120자, 이름 50자, 이메일 254자, 메모·소개 2000자.
이메일은 trim/소문자 정규화. 시간표는 종료>시작이며 같은 요일 시간 중복 불가, 경계 접촉 허용.
과거 날짜는 기한이 지난 일정/이미 완료된 작업 기록을 위해 허용한다.
팀원 모두 팀 작업 편집·삭제 가능하며, 멤버 제거·팀 정보 수정·팀 삭제는 팀장만 가능하다.
담당 배정/팀원 변경/가입은 팀 행 비관적 잠금으로 동시성 경쟁을 직렬화한다.

## 알림·채팅·AI 추가 경로

| 경로 | 메서드 | 동작 |
|---|---|---|
| `/notifications` | GET | 개인 알림 HTML |
| `/notifications/feed` | GET | JSON {unread, notifications}, 개인 전용 |
| `/notifications/read` | POST | key 입력, 본인 알림 읽음 (멱등) |
| `/notifications/read-all` | POST | 현재 개인 알림 모두 읽음 |
| `/teams/{id}/chat` | GET/POST | 채팅 HTML / body 폼 송신 후 리다이렉트 |
| `/teams/{id}/messages` | GET | JSON 대화, after/before 선택 커서, 최대 50개 |
| `/teams/{id}/messages` | POST | JSON {body}, 최대 2000자, 201 + 저장 메시지 |
| `/teams/{id}/events` | GET | SSE: ready/messages/access-revoked, after·Last-Event-ID |
| `/recommendations` | GET/POST | 입력 일정 목록 / 실제 로컬 AI 생성 결과 HTML |

읽음·송신·추천 생성은 CSRF 필수. 채팅 모든 경로는 현재 팀원만 접근한다.
잘못된 커서·빈 메시지·길이 초과 400, 미소속 404. SSE는 세션 종료/소속 변경 시 닫는다.
AI가 사용 불가능하면 503, 시간 초과 504, 검증 불가 출력 502, 동시/간격 제한 429.
외부 API·유료 서비스·API 키를 사용하거나 자동으로 다른 제공자에 전환하지 않는다.

## 계정 복구 경로

| 경로 | 메서드 | 입력/동작 |
|---|---|---|
| `/profile/recovery` | GET/POST | 로그인 필요, POST currentPassword로 복구 코드 발급/재발급 |
| `/account/find-email` | GET/POST | code로 본인 이메일 확인 |
| `/account/forgot-password` | GET/POST | email, 동일 확인 응답, SMTP 미설정은 503 |
| `/account/reset` | GET/POST | 메일 fragment의 token을 폼으로 옮김; POST token/password/confirmPassword |
| `/account/reset-with-code` | GET/POST | code/password/confirmPassword |

모든 POST는 CSRF. 복구 코드/토큰은 256비트이고 DB에 SHA-256 해시만 저장.
새 비밀번호는 10자 이상/UTF-8 72바이트 이하, 확인 값 일치. 잘못됨/사용됨/만료됨 400,
IP/이메일 요청 제한 429. 이메일 링크 10분 만료·일회용이며 새 요청은 이전 링크를 무효화한다.
비밀번호 재설정은 코드/링크와 기존 로그인·SSE 세션을 무효화한다. 미리 복구 코드가 없는 사용자의
이메일을 이름으로 찾는 기능은 제공하지 않는다. SMTP 설정은 문서 참고.
