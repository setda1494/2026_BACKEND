# FullCalendar·실제 공휴일 공개 배포 — 2026-11-10 08:07 KST

사용자가 공개 도메인 반영을 명시적으로 요청해 https://campus.setda1494.dev 에 새 통합 release를 반영했다. 대학 유형·지역 필터, FullCalendar 무료 UI, 통합 일정 API, 실제 KASI 연간 캐시가 포함된다.

- 배포 전 Java132개/Node12개/Python6개 통과 및 preview 전용 bootJar 성공. 검증한 UI 자산·템플릿과 archive 일치 확인.
- 이전 운영 서버 정상 종료 후 이전 JAR 및 닫힌 data/unilife.mv.db를0600권한으로 백업했다. 새 public 프로필도 동일 운영 DB를 사용하며 초기화하지 않았다.
- 새 release SHA256:18d38d8d2437897e770e03fcfcac71ca9bf6209fe124e8c10db305d3c4fb4de4. 기존 실행기에서 해시별 불변 JAR로 시작했다.
- 기존 메일·Tunnel·특일정보 키 파일0600 및 파일 해시 유지. 키는 환경변수로 전달했고 실제 값/키 포함 URL을 출력하지 않았다. 공개 초기 수집의 성공 여부를 확인하도록 HolidayService에 원천·연도·건수만 기록하는 로그를 추가했다. 실패 로그도 예외 원문 없이 원천·연도만 기록한다.
- 실제 운영 DB의 공식 KASI 초기 수집 성공 로그:2026년103건,2027년137건. 공휴일·국경일·기념일을 합쳐 중복 제거한 수이며 공휴일만의 수가 아니다. Mock false.
- 동양미래149/연세신촌259/서울대199/고려서울58은 공개 학교 검색 ACTIVE 유지. 연세미래/고려세종 미지원 상태 유지.
- 공개 /login, /register, calendar.js, calendar.css 및 FullCalendar/한국어 locale/Luxon/timezone plugin HTTP200. 모든 확인한 정적 파일은 release와 바이트가 일치했다.
- 실제 HTTPS Chrome에서 지역·전문대학 필터로 동양미래 검색, PC1440×900/모바일390×844·다크reload·가로 넘침 없음/콘솔·페이지 오류 없음 확인. 테스트 계정을 만들거나 가입 폼을 제출하지 않았다.
- 비로그인 /calendar, /api/calendar/events, /profile, /weather는 로그인으로 이동한다. 로그인 뒤 달력·상세·CRUD·16조합 검증은 동일 UI의 분리 preview에서 선행 완료했으며 실제 운영 사용자 비밀번호로 로그인해 재검증하지 않았다.
- 기존 SMTP를 유지했고 실제 메일 재발송은 수행하지 않았다. Cloudflare/DNS/서비스 자동 등록·시스템 설정·Git commit/push 변경 없음.
- 학사일정04:00/특일정보04:15 Asia/Seoul 배치 활성, 최초 수집 활성. 다음 벽시계 배치 도달·장기 운영·실기기/스크린리더 검수는 미관찰이다. Mac/앱이 실행 중이어야 한다.

이전 JAR/DB 백업과 deployment.json, server.log, 공개 PC/모바일 PNG는 Git 제외 output/deployments/20261110-080711-fullcalendar-holidays에 보관한다. 최신 경로는 output/deployments/latest-path.txt. 서버 시작 로그 ERROR/WARN0, 실제 키 및 인코딩된 키가 로그에 없음을 값 출력 없이 검사했다.

재시작으로 기존 세션이 종료될 수 있으므로 사용자는 다시 로그인해 통합 캘린더에서 월/주/일/목록과 공휴일·기념일 필터를 사용할 수 있다. 이전 문서의 공개 미배포·KASI BLOCKED/MOCK 기록은 각 시점 기록이며 현재 상태는 이 문서를 따른다. 기존 오래된 로그인 폼 오류 화면 errorCode 문제는 이번 배포에서 수정하지 않았다.
