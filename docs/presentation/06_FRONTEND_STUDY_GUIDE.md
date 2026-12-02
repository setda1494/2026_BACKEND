> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# 서태웅 프론트엔드 담당 상세 학습 자료

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 담당과 학습 목표

프론트엔드 담당자는 서태웅이다. 별도 학번은 제공되지 않아 적지 않는다. 서버가 HTML을 만든 뒤 JavaScript가 일부 상호작용을 보강하는 구조를 설명하는 것이 목표다. React 컴포넌트·전역 상태 라이브러리·독립 프론트 빌드를 가정하지 않는다. 실제 작성 이력과 발표 담당은 구분한다.

## 1. Mustache와 브라우저의 역할

Controller가 `Model.addAttribute`에 값 이름을 넣고 Mustache가 `{{title}}`로 치환한다. `{{#rows}}`는 목록·참 조건의 section, `{{^rows}}`는 없는 경우의 inverted section, `{{>partials/header}}`는 공통 템플릿이다. `{{...}}` 기본 이스케이프와 원문 HTML 삽입은 보안 효과가 다르다. 브라우저가 HTML을 받은 뒤 JavaScript는 DOM을 찾아 이벤트를 붙인다.

[ViewAdvice.java 15행](../../src/main/java/kr/ac/unilife/web/ViewAdvice.java#L15) / [chat.mustache 4행](../../src/main/resources/templates/chat.mustache#L4)

[csrf.mustache 1행](../../src/main/resources/templates/partials/csrf.mustache#L1) · 원본 1–1행

```html
   1 | <input type="hidden" name="{{csrfParameter}}" value="{{csrfToken}}">
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.


## 2. HTML 폼의 name은 API 계약

수업 폼의 `name=startsAt` 같은 필드명이 Forms.CourseForm의 record 구성요소와 대응한다. 로그인에서는 이메일 입력의 `name`이 `username`이다. 브라우저의 required·maxlength는 사용성을 돕지만 서버 @Valid·업무 검증을 대신하지 않는다. 일반 폼은 POST 후 서버 redirect를 받아 새 HTML 화면으로 이동한다.

[login.mustache 7행](../../src/main/resources/templates/login.mustache#L7) / [Forms.java 20행](../../src/main/java/kr/ac/unilife/web/Forms.java#L20)

## 3. CSRF와 세션

공통 ViewAdvice가 CSRF 값을 Model에 넣고 partials/csrf가 hidden input을 만든다. 채팅 JavaScript는 hidden 값을 읽어 `X-CSRF-TOKEN` 헤더로 보낸다. 현재 사이트의 상대 경로 요청을 사용하므로 인증은 서버 세션과 연결된다. 로그인 정보를 localStorage에 저장하는 코드를 만들었다고 말하지 않는다.

[chat.js 52행](../../src/main/resources/static/js/chat.js#L52)

## 4. 캘린더의 비동기 처리

calendar.js는 DOM과 FullCalendar 존재 여부부터 확인하고, events 콜백에서 범위와 filter를 query로 보낸다. `AbortController`는 이전 요청을 취소하고 sequence는 이미 완료된 과거 응답의 역전을 막는다. response.ok와 JSON content-type을 모두 확인해 세션 만료 후 로그인 HTML을 JSON으로 오해하지 않도록 한다.

[calendar.js 49행](../../src/main/resources/static/js/calendar.js#L49) · 원본 49–65행

```javascript
  49 |     events: (range, success, failure) => {
  50 |       pending?.abort(); pending = new AbortController();
  51 |       const current = ++sequence;
  52 |       status.textContent = '일정을 불러오고 있어요.'; retry.hidden = true;
  53 |       const query = new URLSearchParams({start: range.startStr, end: range.endStr, filter});
  54 |       fetch(`/api/calendar/events?${query}`, {signal: pending.signal, headers: {Accept: 'application/json'}})
  55 |         .then(response => { if (!response.ok || !response.headers.get('content-type')?.includes('application/json')) throw new Error('calendar'); return response.json(); })
  56 |         .then(events => {
  57 |           if (current !== sequence) return;
  58 |           if (!Array.isArray(events)) throw new Error('calendar');
  59 |           success(events);
  60 |           status.textContent = events.length ? `${events.length}개 일정 · 수업은 등록한 요일마다 표시됩니다.` : '이 기간에는 표시할 일정이 없어요.';
  61 |         })
  62 |         .catch(error => {
  63 |           if (current !== sequence || error.name === 'AbortError') return;
  64 |           failure(error); status.textContent = '일정을 불러오지 못했습니다. 로그인을 확인하고 다시 시도해 주세요.'; retry.hidden = false;
  65 |         });
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.


`editable:false`이므로 달력 drag-and-drop이 DB 수정으로 연결되지는 않는다. 날짜 클릭은 `/items/new?kind=EVENT&date=...` 폼으로 이동한다. 종일 일정 end-exclusive와 KST 표시가 핵심이다. 서버 HTML fallback은 JS가 시작되지 않으면 유지되지만 FullCalendar 시작 후 피드 오류 때 자동으로 fallback을 다시 보여 주는 코드는 없고 오류 안내·재시도를 제공한다.

## 5. 채팅의 전송과 수신

POST JSON 응답과 SSE 메시지를 동시에 받으므로 seen Set으로 message.id 중복 출력을 막는다. 내용은 textContent로 넣고 innerHTML로 사용자 메시지를 실행 가능한 HTML로 넣지 않는다. EventSource는 ready·messages·access-revoked를 처리하며 pagehide에서 닫는다. 이전 대화는 before 커서로 50개씩 읽는다. 전송 실패 시 입력 내용은 유지한다.

[chat.js 15행](../../src/main/resources/static/js/chat.js#L15) · 원본 15–27행

```javascript
  15 |   function render(message) {
  16 |     if (seen.has(String(message.id))) return;
  17 |     seen.add(String(message.id));
  18 |     const row = document.createElement('article');
  19 |     row.className = 'chat-message' + (message.mine ? ' chat-mine' : '');
  20 |     row.dataset.messageId = String(message.id);
  21 |     const meta = document.createElement('p'); meta.className = 'chat-meta';
  22 |     const author = document.createElement('strong'); author.textContent = message.senderName;
  23 |     const time = document.createElement('time'); time.textContent = ' ' + message.timeLabel;
  24 |     meta.append(author, time);
  25 |     const body = document.createElement('p'); body.className = 'chat-body'; body.textContent = message.body;
  26 |     row.append(meta, body);
  27 |     const next = Array.from(list.children).find(existing => Number(existing.dataset.messageId) > Number(message.id));
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.


[chat.js 32행](../../src/main/resources/static/js/chat.js#L32) / [ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44)

서버의 ‘실시간’ 구현은 DB 1초 폴링 후 SSE 전송이다. WebSocket으로 오인하지 않는다. 페이지 재연결과 exactly-once 메시지 저장은 같은 보장이 아니다.

## 6. 대학 선택과 알림 배지

university-selector.js는 250ms 지연과 요청 순서 확인을 사용하고, 학교 필터를 바꾸어도 기존 선택을 유지한다. 알림 배지는 notifications.js가 페이지가 보이는 동안 30초마다 `/notifications/feed`를 읽는다. 알림이 브라우저 푸시로 전달되는 것은 아니다.

[university-selector.js 38행](../../src/main/resources/static/js/university-selector.js#L38) / [notifications.js 13행](../../src/main/resources/static/js/notifications.js#L13)

## 7. 테마·반응형·접근성

테마는 theme.js의 `unilife-theme` localStorage와 HTML data-theme을 사용한다. app.js는 버튼 aria 속성을 동기화한다. 모바일 메뉴에는 inert·Escape·포커스 이동·Tab 순환이 있고, 확인 대화상자는 취소 시 원래 버튼으로 돌아간다. 이런 코드가 있다고 실제 모든 보조기기에서 접근성 검증을 완료한 것은 아니다.

[app.js 46행](../../src/main/resources/static/js/app.js#L46) / [theme.js 5행](../../src/main/resources/static/js/theme.js#L5)

## 8. 복구 링크와 소스 뷰어

recovery.js는 URL fragment의 token을 폼으로 옮긴 후 주소 표시를 정리한다. 자료에는 실제 token 값을 넣지 않는다. source.js는 소스의 줄바꿈 버튼 표시를 바꿀 뿐 서버 파일을 수정하지 않는다.

[recovery.js 3행](../../src/main/resources/static/js/recovery.js#L3) / [source.js 5행](../../src/main/resources/static/js/source.js#L5)

## 화면 템플릿 전체 목록

| 실제 템플릿 경로 | 역할 |
| --- | --- |
| [academic-changes.mustache](../../src/main/resources/templates/academic-changes.mustache#L1) | 학사일정 변경 전후 표시 |
| [calendar.mustache](../../src/main/resources/templates/calendar.mustache#L1) | FullCalendar·HTML fallback·상세 dialog |
| [chat.mustache](../../src/main/resources/templates/chat.mustache#L1) | 팀 채팅 DOM·폼 |
| [course-form.mustache](../../src/main/resources/templates/course-form.mustache#L1) | 화면 또는 입력 폼: course-form |
| [courses.mustache](../../src/main/resources/templates/courses.mustache#L1) | 화면 또는 입력 폼: courses |
| [dashboard.mustache](../../src/main/resources/templates/dashboard.mustache#L1) | 사용자 요약 위젯 |
| [error.mustache](../../src/main/resources/templates/error.mustache#L1) | 화면 또는 입력 폼: error |
| [find-email.mustache](../../src/main/resources/templates/find-email.mustache#L1) | 화면 또는 입력 폼: find-email |
| [forgot-password.mustache](../../src/main/resources/templates/forgot-password.mustache#L1) | 화면 또는 입력 폼: forgot-password |
| [item-form.mustache](../../src/main/resources/templates/item-form.mustache#L1) | 화면 또는 입력 폼: item-form |
| [items.mustache](../../src/main/resources/templates/items.mustache#L1) | 화면 또는 입력 폼: items |
| [login.mustache](../../src/main/resources/templates/login.mustache#L1) | 세션 로그인 폼 |
| [notifications.mustache](../../src/main/resources/templates/notifications.mustache#L1) | 화면 또는 입력 폼: notifications |
| [operations.mustache](../../src/main/resources/templates/operations.mustache#L1) | 지정 관리자 읽기 상태 |
| [partials/assets.mustache](../../src/main/resources/templates/partials/assets.mustache#L1) | 공통 CSS·테마·JS |
| [partials/auth-footer.mustache](../../src/main/resources/templates/partials/auth-footer.mustache#L1) | 재사용 부분 템플릿: auth-footer |
| [partials/auth-header.mustache](../../src/main/resources/templates/partials/auth-header.mustache#L1) | 재사용 부분 템플릿: auth-header |
| [partials/calendar-school.mustache](../../src/main/resources/templates/partials/calendar-school.mustache#L1) | 재사용 부분 템플릿: calendar-school |
| [partials/completion-form.mustache](../../src/main/resources/templates/partials/completion-form.mustache#L1) | 재사용 부분 템플릿: completion-form |
| [partials/csrf.mustache](../../src/main/resources/templates/partials/csrf.mustache#L1) | POST hidden CSRF |
| [partials/dialog.mustache](../../src/main/resources/templates/partials/dialog.mustache#L1) | 재사용 부분 템플릿: dialog |
| [partials/footer.mustache](../../src/main/resources/templates/partials/footer.mustache#L1) | 공통 마무리·스크립트 |
| [partials/header.mustache](../../src/main/resources/templates/partials/header.mustache#L1) | 로그인 공통 탐색·워크스페이스 시작 |
| [partials/icons.mustache](../../src/main/resources/templates/partials/icons.mustache#L1) | 재사용 부분 템플릿: icons |
| [partials/item-summary.mustache](../../src/main/resources/templates/partials/item-summary.mustache#L1) | 재사용 부분 템플릿: item-summary |
| [partials/new-password.mustache](../../src/main/resources/templates/partials/new-password.mustache#L1) | 새 비밀번호와 확인 입력 |
| [partials/recovery-footer.mustache](../../src/main/resources/templates/partials/recovery-footer.mustache#L1) | 재사용 부분 템플릿: recovery-footer |
| [partials/recovery-header.mustache](../../src/main/resources/templates/partials/recovery-header.mustache#L1) | 재사용 부분 템플릿: recovery-header |
| [partials/theme-toggle.mustache](../../src/main/resources/templates/partials/theme-toggle.mustache#L1) | 재사용 부분 템플릿: theme-toggle |
| [partials/university-selector.mustache](../../src/main/resources/templates/partials/university-selector.mustache#L1) | 재사용 부분 템플릿: university-selector |
| [partials/weather-widget.mustache](../../src/main/resources/templates/partials/weather-widget.mustache#L1) | 재사용 부분 템플릿: weather-widget |
| [partials/week-days.mustache](../../src/main/resources/templates/partials/week-days.mustache#L1) | 재사용 부분 템플릿: week-days |
| [partials/work-options.mustache](../../src/main/resources/templates/partials/work-options.mustache#L1) | 재사용 부분 템플릿: work-options |
| [preferences.mustache](../../src/main/resources/templates/preferences.mustache#L1) | 위젯·알림 설정 |
| [profile.mustache](../../src/main/resources/templates/profile.mustache#L1) | 계정·대학 설정 |
| [recommendations.mustache](../../src/main/resources/templates/recommendations.mustache#L1) | 화면 또는 입력 폼: recommendations |
| [recovery-settings.mustache](../../src/main/resources/templates/recovery-settings.mustache#L1) | 현재 비밀번호 확인·복구 코드 표시 |
| [register.mustache](../../src/main/resources/templates/register.mustache#L1) | 회원가입·학교 선택 |
| [reset-code.mustache](../../src/main/resources/templates/reset-code.mustache#L1) | 화면 또는 입력 폼: reset-code |
| [reset-password.mustache](../../src/main/resources/templates/reset-password.mustache#L1) | 화면 또는 입력 폼: reset-password |
| [source.mustache](../../src/main/resources/templates/source.mustache#L1) | 배포 소스 검색·본문 |
| [study-plan.mustache](../../src/main/resources/templates/study-plan.mustache#L1) | 학습계획·공강·분할 폼 |
| [task-form.mustache](../../src/main/resources/templates/task-form.mustache#L1) | 화면 또는 입력 폼: task-form |
| [team-availability.mustache](../../src/main/resources/templates/team-availability.mustache#L1) | 팀 공통 공강 |
| [team-detail.mustache](../../src/main/resources/templates/team-detail.mustache#L1) | 화면 또는 입력 폼: team-detail |
| [team-form.mustache](../../src/main/resources/templates/team-form.mustache#L1) | 화면 또는 입력 폼: team-form |
| [teams.mustache](../../src/main/resources/templates/teams.mustache#L1) | 화면 또는 입력 폼: teams |
| [weather.mustache](../../src/main/resources/templates/weather.mustache#L1) | 화면 또는 입력 폼: weather |

## 자체 JavaScript와 CSS 전체 목록

| 경로 | 종류 | 역할 |
| --- | --- | --- |
| [app.css](../../src/main/resources/static/css/app.css#L1) | CSS | 화면 스타일·컴포넌트·반응형 규칙: app |
| [calendar.css](../../src/main/resources/static/css/calendar.css#L1) | CSS | 화면 스타일·컴포넌트·반응형 규칙: calendar |
| [enhancements.css](../../src/main/resources/static/css/enhancements.css#L1) | CSS | 화면 스타일·컴포넌트·반응형 규칙: enhancements |
| [source.css](../../src/main/resources/static/css/source.css#L1) | CSS | 화면 스타일·컴포넌트·반응형 규칙: source |
| [weather.css](../../src/main/resources/static/css/weather.css#L1) | CSS | 화면 스타일·컴포넌트·반응형 규칙: weather |
| [app.js](../../src/main/resources/static/js/app.js#L1) | JS | 테마 버튼·현재 메뉴·모바일 메뉴·확인 dialog·토스트·목록 필터 |
| [calendar.js](../../src/main/resources/static/js/calendar.js#L1) | JS | FullCalendar fetch·경쟁 응답 처리·일정 dialog |
| [chat.js](../../src/main/resources/static/js/chat.js#L1) | JS | POST JSON·EventSource·중복 렌더링 방지·이전 메시지 |
| [notifications.js](../../src/main/resources/static/js/notifications.js#L1) | JS | 알림 JSON 30초 조회·배지 |
| [recovery.js](../../src/main/resources/static/js/recovery.js#L1) | JS | URL fragment 복구 값과 코드 복사 |
| [source.js](../../src/main/resources/static/js/source.js#L1) | JS | 소스 줄바꿈 표시 |
| [theme.js](../../src/main/resources/static/js/theme.js#L1) | JS | 브라우저 테마 상태·탭 간 동기화 |
| [university-selector.js](../../src/main/resources/static/js/university-selector.js#L1) | JS | 학교 검색 필터·250ms 지연·선택 유지 |

`static/js/vendor/`의 FullCalendar·한국어 locale·Luxon·연결 플러그인은 외부 라이브러리이며 버전·라이선스·PROVENANCE 파일을 함께 둔다. 대학 CSV와 배경 이미지·favicon도 리소스다. vendor minified 내부 함수 전체를 팀 자체 구현으로 설명하지 않는다.

## 프론트 담당자가 보여 줄 코드 네 곳

1. `login.mustache`의 name=username과 partials/csrf → SecurityConfig POST 처리 연결.
2. `calendar.js` events fetch → CalendarController events → JSON 시간대 변환.
3. `chat.js` textContent·seen·EventSource → ChatService·ChatStreams.
4. `theme.js` localStorage와 `app.js` aria·모바일 메뉴 → 브라우저 상태와 DB 설정 구분.

## 확인 연습

- DB 연결 코드를 JavaScript에서 찾으려 하지 말고 HTTP 계약과 Controller를 찾는다.
- 서버의 ‘저장 성공’과 화면에만 적용된 테마·필터를 구분해 말한다.
- 네트워크 오류·세션 만료·빈 결과·권한 종료 화면이 각각 어떤 코드 경로인지 찾는다.
- required를 제거했다고 서버 권한까지 사라지는지 설명한다.
- CSS 변수·breakpoint는 실제 파일을 열어 확인하며 임의 디바이스 지원 완료를 주장하지 않는다.
- 운영에서 전송·삭제 실습을 하지 않고 기존 테스트 코드와 원문을 읽는다.


## 세션 인증과 JWT 비교 보완 (2026-12-02)

**확인 사실:** Campus는 Spring Security 폼 로그인, 서버 세션, JSESSIONID 쿠키를 사용한다. JWT 발급·Bearer 인증은 이번 로컬 소스에 추가했고, 갱신 토큰과 분산 세션 저장소는 없다. **해석:** 아래 선택 이유는 현재 코드와 배포 구조에 적합한 이유이다. 당시 팀의 의사결정 기록을 확인한 것으로 표현하지 않는다.

| 항목 | 현재 세션 방식의 장점과 부담 | JWT를 도입할 때의 장점과 부담 |
|---|---|---|
| 현재 구조와의 연결 | 같은 Spring Boot 앱이 Mustache 화면과 API를 제공하고 formLogin을 활용한다. 별도 토큰 발급·갱신 로직을 추가할 필요가 적다. | 독립 클라이언트·API 등에서 여러 서버의 서명 검증에 활용할 수 있다. 발급·키 관리와 검증 설계가 필요하다. |
| 인증 상태 | 서버가 인증 상태를 관리하고 브라우저에는 세션 식별자를 전달한다. 세션 저장 공간과 수명 관리가 필요하다. | 서명 토큰의 클레임을 검증한다. 일반적인 서명 JWT는 내용의 기밀성을 보장하지 않는다. |
| 로그아웃·계정 변경 | 기본 로그아웃은 현재 세션을 무효화한다. Campus는 후속 요청에서 자격 버전을 대조한다. | 만료 전 강제 폐기는 denylist, 버전 조회, 짧은 만료와 갱신 정책 등을 별도로 설계해야 한다. |
| 확장 | 여러 앱 인스턴스에서는 공유 세션 또는 고정 라우팅과 장애 정책을 검토한다. 현재 분산 세션 구현은 없다. | 검증 서버가 서명을 확인하도록 구성할 수 있다. 갱신·폐기와 업무 권한 조회까지 모두 무상태가 된다는 뜻은 아니다. |
| 브라우저 보안 | 자동 전송 쿠키 때문에 CSRF 대책이 필요하다. HttpOnly·SameSite=Lax 및 public 프로필의 Secure 설정이 있다. | 쿠키에 담으면 CSRF 대책을 검토한다. JavaScript 저장소에 두면 XSS에 의한 토큰 접근을 고려한다. JWT 자체가 보안 우위를 보장하지 않는다. |

**최승주 40초 설명:** “Campus는 화면과 API를 같은 Spring Boot 앱에서 제공하고 Spring Security 폼 로그인을 사용합니다. 현재 구조에서는 서버 세션으로 인증 상태를 관리하면 별도 토큰 발급과 갱신 로직을 추가하지 않고 연결할 수 있습니다. 로그아웃과 비밀번호 변경 후 자격 버전 확인도 서버에서 관리합니다. 다만 세션 저장 비용과 다중 서버에서의 공유 문제가 있고, JWT도 도입하면 만료와 폐기 정책이 필요합니다. 당시 의사결정 기록을 확인한 것은 아니며, 현재 구조에 적합한 이유를 설명드린 것입니다.”

**서태웅 25초 설명:** “화면은 폼으로 이메일과 비밀번호를 보내고, 이후 브라우저가 JSESSIONID 쿠키를 전달합니다. 프론트엔드에서 JWT를 저장하거나 갱신하지 않습니다. 쿠키는 전달 수단이고 JWT는 토큰 형식이므로 JWT도 쿠키에 담을 수 있습니다. 인증 정보의 보관 방식과 전송 방식을 구분해서 설명하겠습니다.”

실제 코드 근거: [SecurityConfig.java L26](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java), [SecurityConfig.java L31](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java), [AccountService.java L36](../../src/main/java/kr/ac/unilife/service/AccountService.java), [CredentialVersionFilter.java L18](../../src/main/java/kr/ac/unilife/config/CredentialVersionFilter.java), [application.properties L10](../../src/main/resources/application.properties), [application-public.properties L4](../../src/main/resources/application-public.properties), [csrf.mustache L1](../../src/main/resources/templates/partials/csrf.mustache).

일반 원리 참고: [Spring Security 6.5 세션 관리](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/session-management.html), [Spring Security 로그아웃](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html), [OWASP JWT 지침](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html). 외부 자료는 일반 원리를 설명하며 Campus의 구현 증거를 대신하지 않는다.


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


## Postman 네이티브 검수와 도구·라이브러리 보완 (2026-12-02)

Postman Desktop 12.39.2 Local Runner에서 실제 원본 가져오기·v3 YAML 전환·15개 요청 전체 실행을 확인했다. 테스트 30개 통과, 실패·오류·건너뜀 0개이다. 도구·인증·라이브러리와 실제 버전은 [TOOLS_AUTH_LIBRARIES.md](TOOLS_AUTH_LIBRARIES.md), 앱 실행 근거와 로컬 매니페스트 수정은 [POSTMAN_NATIVE_VERIFICATION.md](POSTMAN_NATIVE_VERIFICATION.md)를 참고한다. Gmail SMTP는 현재 535/5.7.8 인증 거부로 미해결이며, 메일 수신 성공으로 표현하지 않는다.
