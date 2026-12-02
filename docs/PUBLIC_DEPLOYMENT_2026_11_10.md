# 학사일정·날씨 공개 배포 — 2026-11-10 KST

사용자가 명시적으로 공개 도메인 반영을 승인했다.

- URL: https://campus.setda1494.dev
- 검증한 release SHA256: e9d3544b1b697322afb6fd3aa650c390789035734913b0e075f8f799ea301533
- 이전 JAR·종료 상태 H2 백업 후 새 public 프로필로 시작. 기존 SMTP 사용 설정 유지.
- 학교442개 seed 및 nullable university FK/신규 학사 테이블 초기화 완료 후 준비 상태 확인.
- 동양미래대·연세신촌 초기 수집 ACTIVE. 고려대/서울대 조사 대기, 나머지는 수동 일정 사용.
- 자동 배치 CALENDAR_SYNC_ENABLED=true, 매일04:00 Asia/Seoul. 최초 수집은 startup 플래그로 한 번 실행.
- 공개 /login·/register·calendar.css·weather.css·university-selector.js HTTP200. 정적 파일=검증 소스 일치.
- 실제 HTTPS 모바일 브라우저에서 연세 캠퍼스 검색 결과/정상 상태, 다크 전환·reload 유지, 가로 넘침0·브라우저 오류0.
- /profile·/calendar·/weather 비로그인 접근은 로그인으로 이동.
- 운영에 검증 계정을 만들거나 실제 사용자 로그인·메일 전송을 추가 수행하지 않았다.
- 로그인 뒤 설정에서 학교를 선택/저장하면 학사일정과 대표지역 당일/7일 날씨를 사용한다.
- 실제04:00 배치 도달·장기 운영은 미관찰. Mac/앱이 실행 중이어야 한다.
- Git commit/push, Cloudflare/DNS/기존 비밀 설정 변경 없음.

증거/이전 release/DB 백업은 Git 제외 output/deployments/latest-path.txt가 가리키는 폴더에 보관한다.
정상 동기화가 안 되는 학교는 공식 원문/수동 등록 안내를 유지한다. 날씨는 Open-Meteo 무료비상업용 대표지역 예보다.
