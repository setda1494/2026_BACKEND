# 전국 대학 학사일정 Implementation Plan

Goal: 학교 선택 → 검증된 공식 일정 동기화 → 개인/수업/팀 일정과 통합 표시.
Spec: 사용자 첨부 c3ca1484-5729-4a5e-8714-04aadb764fee/붙여넣은 텍스트.txt.
Architecture: nullable user university association + stable catalog keys; shared calendar entities/provider interface + fixed official source allowlist + per-school cached sync. Read-only integrated monthly calendar.
Constraints: Spring Boot/Mustache 유지, 운영 DB·현재 공개 release 보존, 유료 API/SETDA 접근/새 배포 금지, 인증/CSRF 유지. 사용자 즉시 구현 지시에 따라 계획 승인 추가 질문 없이 실행.

- [x] Catalog: University/repository + sourced seed catalog, anonymous bounded GET search, registration/profile optional validated university selection. Old form constructors remain valid. Tests names/campuses/invalid choice/user preservation.
- [x] Providers: UniversityCalendarProvider supports/fetchEvents/validateSource/metadata. Official source/robots/terms investigation before enable. Fixtures separate from live fetch. Exact URL HTTPS/no redirects/IP/size/timeout safeguards, text-only extraction.
- [x] Sync: UniversityCalendarSource/AcademicEvent/CalendarSyncRun, unique source+externalKey, content hash updates, nonempty validation, prior data preserved on errors/zero, one per-source JVM lock + DB row lock, cooldown/retries capped. Scheduler 04:00 Asia/Seoul off in tests/preview unless explicitly enabled.
- [x] Calendar: schoolSummary(email,from,to) map API, month/filter bounds, inclusive date ranges, school isolation, personal/course/team preserved; official provenance/last sync/status and manual fallback. Tests isolation/reuse/period boundaries.
- [x] Verify: complete Gradle/Node/Python, isolated preview DB and migration from copied old DB, official live fetch bounded separately, browser light/dark/mobile. One read-only review then bounded correction. Update README/HANDOFF/PROGRESS and extension/source docs. No production deploy without new approval.

Review focus: cross-year dates; empty/changed HTML preserves old events; school switch preserves private data; identity across moved dates; unsupported/restricted sources remain inactive; untrusted source cannot inject markup/URLs; duplicate sync requests reuse results.

Weather extension: 17시도 대표지역 오늘/7일, 서버측 Open-Meteo 무료비상업 API·지역 캐시/실패보존, 모의7+실제 HTTP 회귀1과 외부 응답 검증.
검증된 HTML2개 외 REST/ICS/파일 및2개 조사 학교는 미지원/대기라는 제한을 확장 문서에 명시했다. 공개 배포는 별도 승인 단계다.
