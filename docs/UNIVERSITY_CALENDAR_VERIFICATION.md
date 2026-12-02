> 2026-11-10 업데이트: 사용자 승인으로 공개 배포 완료. 아래는 배포 전 개발 검증 이력이며,
> 공개 검증/제한은 [PUBLIC_DEPLOYMENT_2026_11_10.md](PUBLIC_DEPLOYMENT_2026_11_10.md)를 참조한다.

# 대학 학사일정·날씨 통합 검증 — 2026-11-09

## 결과와 실행 구분

검증 대상은 새 소스와 localhost:18371의 분리된 preview DB다. 공개 도메인은 이전 배경/글래스 UI release를 유지한다.
새 기능의 운영 배포·운영 DB 변경·SMTP/Tunnel/DNS 변경·Git commit/push는 하지 않았다.

| 검증 | 결과 |
| --- | --- |
| Gradle test / bootJar | Java96, 실패/오류/생략0, BUILD SUCCESSFUL |
| Node | 기존12 통과, 신규 calendar/대학 검색 JS 구문 검사 |
| Python | 기존4 통과 |
| 실제 대학 수집 | 동양미래대·연세대 각각 ACTIVE, 정상 동기화 시각·원문 링크·실제 일정 표시 |
| 실제 날씨 요청 | 서울 대표지역 current+daily7일, Asia/Seoul, 정상 표시 |
| 브라우저 | 8화면×2테마×2크기=32조합, 가로 넘침0·axe 위반0 |
| 기존 DB 이관 | 두 이전 DB 복사본의 기존 테이블 행 수/데이터 해시 유지 |

모의/fixture 테스트와 실제 외부 요청을 구분한다. API 데이터 가용성과 미래의 HTML 구조를 보장하지 않는다.

## Java 테스트 범위

기존58개를 유지하고 신규38개를 추가했다.

- 대학 목록/CSV/URL7: 공식442개, 안정적인4연동 key, 캠퍼스 구분, 검색 상한/와일드카드 escape,
  빈 학교 선택·잘못된 ID, CSV 인용/개행, HTTPS 주소, 학교 변경 후 개인 과제/팀 보존.
- 통합 캘린더5: 주간 수업의 월 범위, 사용자 소유 일정, 현재 팀 소속, 연말/연초 포함 종료일,
  학교 원문·미지원 fallback, 잘못된 필터/월400.
- 공급자 fixture7: 동양미래 실제 학년도/visible-script 날짜 일치,126행, 겨울방학·다음2월,
  연세86개 고유 이벤트와 월 경계, 구조 변경/빈 목록 실패, robots/고정URL.
- 동기화11: 중복 방지, 날짜 수정/hash, empty/failure 이전 데이터 보존, 실패 이력,
  학교 격리·같은 학교 사용자 캐시 재사용, cooldown, 동시 호출 단일 fetch,
  반복 제목의 모호한 변경 실패, 학년도 cohort 분리, 기존 키의 동일 행 전환/안전한 부분 캐시 확장.
- 날씨7: 고정 clock의 한국 자정,7일/부분 응답, 지역 공유 캐시·실패 backoff,
  stale 보존, 잘못된 timezone, 미선택 무호출,17지역 매핑.
- 실제 닫힌 트랜잭션 HTTP1: 학교 선택 사용자의 /weather·dashboard·profile200 및 지역 API 재사용.

독립 읽기 전용 리뷰의 두 문제를 RED로 재현한 뒤 수정했다.
학교 lazy loading은 UserRepository의 EntityGraph로 보완했다. 반복 제목의 항목 삭제/삽입은
안전한 동일성 판단이 어려워 전원 보존/실패 처리하며 원천연도별 identity cohort를 분리한다.
연말 신규 원천이 미공개여도 이미 발표된 다음1~2월 독립 항목이 남도록 전체 학년도를 캐시한다.

## 실제 브라우저/외부 연동

별도 임시 Chrome 세션, PC1440×900·모바일390×844.
32조합 화면: 대시보드, 통합 캘린더, 날씨, 설정, 가입, 시간표, 개인 할 일, 팀 목록.
라이트/다크, 실제 WebP/glass를 유지했다. 자동 검사에서 이미지/일부 잘린 텍스트 명암 incomplete가 남아 AA 전체 준수로 주장하지 않는다.

실제 흐름:

1. demo 소유자 로그인 → 설정에서 동양미래 검색/선택/저장 → 공식11월 일정5개와 학교 출처 확인.
2. 실제 서울 날씨 오늘+7칸, 모델 현재 기온/최저/최고/강수 확률과 조회 시각 확인.
3. 학교 선택 상태를 보존한 서버 재시작 후 프로필/날씨/캘린더 정상 렌더링.
4. 별도 브라우저 신규 가입 → 연세 검색의 미래/신촌 구분 → 신촌 선택 → 로그인 → 공식11월 일정7개와 연세 출처 확인.
5. 신규 가상 계정을 고려대로 변경 → PENDING/공식 링크/학교 일정0개·수동 등록 fallback 확인.

서울 모델 날씨는 관측값/캠퍼스 정밀 예보가 아니다. 기상청 직접 API가 아니라 무료 Open-Meteo best_match이며
전용 KMA feed의 업데이트 중단을 문서로 확인해 사용하지 않았다. 실제 응답은 서버가 고정 좌표로 받았다.
개인정보/학생 일정/학교 이메일을 외부 예보 API에 보내지 않았다.

## 기존 DB 보존 검사

운영 DB를 열거나 멈추지 않고, 이전 종료 상태 백업을 복사해 localhost:18372에서 새 JAR를 실행한 뒤 종료했다.
`migration-before.txt`/`migration-after.txt`: 기존 사용자2/복구코드1 등 원래9개 테이블 행 수와 값 해시 일치.
`migration-demo-before.txt`/`migration-demo-after.txt`: 사용자2·수업4·개인 일정7·팀1·소속2·팀 작업3을 포함해 전체 해시 일치.
새 nullable university_id는 비교 대상 기존 열에서 제외했다. 비밀번호/이메일 원문을 보고서에 출력하지 않았다.
테스트 파일은600권한이며 Git 제외 output 내부에만 있다.

## 증거와 미검증

`output/university-calendar/`:
- build.log, js.log, python.log, weather-page-red.log, identity-red.log.
- browser-report.json, axe-*.json, screenshot *.png.
- live-calendar-dongyang.json, live-calendar-yonsei.json, live-weather.json, unsupported-school.json.
- migration*-before/after.txt, 이전 source archive, preview PID/log, final-summary.json.

fixture 출처·hash는 src/test/resources/calendar-fixtures/PROVENANCE.json, 전국 목록 출처는 docs/catalog/에 있다.
원본 사이트에 접근한 테스트와 fixture 회귀 테스트를 각각 구분해서 유지한다.

미검증: 실제04:00 벽시계 도달 배치, 장기 운영/서버 재부팅, Safari·VoiceOver·실제 휴대폰,
공개 사이트에서 새 기능과 실제 사용자 계정·메일 재검증. 공개 반영은 별도 사용자 승인 이후에 수행한다.
공식 명확한 일정 ID가 없어 제목 자체 수정/취소의 완전 자동 매칭은 미완료다. 안전하게 기존 데이터를 보존하고 원문 확인이 필요하다.


최종 보강 확인: 원천연도 키/전체 학년도 캐시 이관 후 실제2027년2월 단독 일정(2/23 포함)과 최신 성공 시각을 확인했다.
새 캘린더/날씨의 최종8조합을 추가 재검사해 위반/넘침0, 날씨7칸·현재 메뉴 표시를 확인했다.
초기 이관 probe는 전체 학교 초기화 전 너무 빨리 종료하여 shutdown 오류가 있었으므로 최종 증거에서 제외했다.
최종 이관은 학교/출처 초기화 완료를 확인한 뒤 정상 종료했고 두 케이스 모두 오류0·기존 행 해시 일치였다(migration-final.log, migration-demo-final.log).
