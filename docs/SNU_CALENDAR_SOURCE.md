# 서울대학교 공식 학사일정 연동

공식 경로는 https://www.snu.ac.kr/academics/resources/calendar 이다. 이전 `/education/resources/calendar` 조사 실패와 구분한다. 기본 JDK21 HttpClient와 격리 Chrome에서 정상 HTTPS 응답을 받았으며 인증서 검증을 비활성화하지 않았다.

고정 경로에 GET `?year=2025`, `?year=2026`을 사용한다. 연도는2000~2100의 숫자만 허용한다. robots.txt에서 UniversityLifeCalendar에 적용되는 일반 사용자 에이전트 그룹은 Allow:/다. 이름이 지정된 봇 금지 그룹은 기존 공통 선택 규칙으로 구분한다. robots는 접근 신호이며 포괄적 저작권 재이용 허가가 아니다.

section.calendar의 학년도 h3와12개 month-text를 검증한다.3~12월은 해당 학년도,1~2월은 다음해다. 각 월의 work/day/desc를 모두 파싱하고 빈 월이나 행 구조 변경은 실패 처리해 기존 정상 데이터를 보존한다. 날짜에 명시된 연도/월과 생략된 종료 월을 처리하되 제목 속2027년을 일정 시작 연도로 쓰지 않는다.

실제2025학년도60개,2026학년도58개 일정이다. 예:2026-03-30~04-03,2026-12-15~2027-02-26. 전체 학년도 캐시와 학년도 접두사 키는 기존 공통 동기화를 따른다. 로그인·키·CAPTCHA 없이 공개 사실 일정과 공식 링크만 사용한다.

원문은 src/test/resources/calendar-fixtures/snu-{2025,2026}.html 및 snu-robots.txt다. 캡처 시각/URL/바이트/SHA-256은 SNU_PROVENANCE.json에 있다. fixture 파서 테스트와 실제 서버 수집 검증은 구분한다. 실행 결과는 [SNU_KOREA_VERIFICATION.md](SNU_KOREA_VERIFICATION.md)를 따른다.
