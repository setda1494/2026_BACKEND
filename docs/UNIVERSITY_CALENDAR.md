# 전국 대학 선택·공식 학사일정 확장

## 현재 범위

- 전국 공개 목록 442캠퍼스(대학262/전문대학180), 17시도, 학교명·캠퍼스·지역 검색/자동완성.
- 회원가입과 설정에서 선택/변경. 학교 미선택 또는 미지원 학교도 개인 관리 기능 사용 가능.
- 공개 배포: 동양미래대학교 본교, 연세대학교 신촌캠퍼스, 서울대 관악, 고려대 서울 실제 수집 ACTIVE.
- 서울대·고려대 추가분은 사용자 승인 후2026-11-10 07:19 KST 공개 반영했다. 종료 상태 DB/이전 JAR 백업 및 실제 도메인의 두 학교 정상 상태를 확인했다.
- 나머지는 MANUAL_ONLY. 고려대 세종·연세대 미래를 서울/신촌 일정으로 대체하지 않는다.
- 대학 목록은 공식2025기준/기준일2026-03-18 snapshot이다. 현재 운영·폐교·통합 상태나 전체 학교의 자동 연동 지원을 보장하는 명부가 아니다.
- 키 없는 공개 다운로드를 사용했다. 별도 대학 기본정보 API는 serviceKey가 필요하며, 현재 기능 사용에 키 설정은 필요하지 않다.
- 자세한 공식 URL·조건·응답 증거: [UNIVERSITY_SOURCES.md](UNIVERSITY_SOURCES.md), [목록 provenance](catalog/university-catalog-provenance.json).

## 데이터와 경계

| 구조 | 책임 |
| --- | --- |
| University | 안정적 내부 catalogKey, nullable officialCode, 이름/캠퍼스/지역/공식 주소, 지원 상태/시각 |
| AppUser.university | nullable FK. 기존 사용자는 미선택으로 보존 |
| UniversityCalendarSource | 학교별 고정 공급자·출처·enabled·시도/성공 시각·상태 |
| AcademicEvent | source+externalKey 유일, 제목/본문/포함 종료일/시간/종일/카테고리/출처/hash/status/관측 시각 |
| CalendarSyncRun | 시작/종료·성공/실패·수집/생성/수정 수·안전한 오류 요약 |

개인 WorkItem, Course, Team/TeamTask를 학사일정으로 복사하거나 학교 변경 시 삭제하지 않는다.
다운로드에는 학교 공식 고유코드가 없어 officialCode는 null이다. INSTT_CODE는 제공기관 코드라 학교 코드로 오용하지 않는다.
내부키는 이름/본분교/지역 해시 및 기존4개 연동 alias다. 개명·통합 등은 이후 목록 갱신 시 alias/이관 확인이 필요하다.
H2의 기존 ddl-auto=update를 유지하고 nullable 연관 및 새 테이블만 추가했다. 실서버 반영은 종료 상태 DB 백업 후 별도 승인 단계다.
기존 DB 백업과 수업/팀/작업이 있는 이전 demo DB의 복사본 모두 새 JAR로 마이그레이션한 뒤 원래 테이블 행 수/데이터 해시가 같음을 검증했다.

## 공급자와 요청 제한

`UniversityCalendarProvider`: supports(university), fetchEvents(university,Period), validateSource(), getSourceMetadata().
현재 구현은 검증된 공식 HTML4형식이다. REST/ICS/공식 파일은 인터페이스의 확장 지점이며 실제 feed 확보 전 구현·지원 완료로 표시하지 않는다.

- URL은 코드의 고정 HTTPS allowlist. 사용자/DB 임의 URL 요청 기능 없음.
- 리다이렉트 금지, 공개 IP 확인, 연결8초/전체20초, 2MB 제한.
- robots 정책을 확인하고 명시적 허용 범위만 수집. robots 허용을 저작권의 포괄적 재배포 허가로 해석하지 않는다.
- 원본 HTML/정책 15분 캐시, 정규화 이벤트는 DB에 학교별 공유. 로그인 사용자 수에 비례해 수집하지 않는다.
- 학교당 일일 한 배치. 한 배치에서 필요한 원천 연도는 최대2개만 조회한다.
- source별 JVM 락 + DB 행 잠금 + 마지막 시도 후900초 제한. 자동 즉시 재시도 없음, 다음 스케줄/제한을 통과한 운영자 실행에서 재시도.
- 네트워크 동안 DB 트랜잭션을 열지 않으며, 반영은 별도 트랜잭션으로 원자 처리한다.
- 비어 있음/구조 변경/중복 키/모호한 반복 제목 변경이면 FAILED/DEGRADED, 기존 정상 데이터·성공 시각 보존.
- 동양미래대는3월~다음2월 학년도다. 전체 원천 학년도를 캐시해 다음 해 독립적인1~2월 일정도 보존한다. UI는 요청한 월만 조회한다.
- 원천에 안정적 일정 ID가 없어 `원천연도:제목+발생순번 해시`를 사용한다. 날짜만 바뀐 정상 동일 키는 update한다.
  반복 제목 개수 변경은 안전하게 자동 매칭할 수 없어 실패/보존한다. 제목 자체 변경/명시되지 않은 취소는 수동 원문 확인이 필요하며 과거 항목을 추측으로 일괄 삭제하지 않는다.

## 자동/수동 실행

기본 실행은 `CALENDAR_SYNC_ENABLED=true`이며 매일 **04:00 Asia/Seoul**에 배치한다.
처음 비어 있는 DB를 채우거나 운영자가 수동 수집하려면 시작할 때 `CALENDAR_SYNC_ON_STARTUP=true`를 사용한다.
이 플래그는 AppReady에서 한 번만 실행하며 같은900초 제한을 따른다. 테스트/로컬 미리보기에서는 주기 배치를 껐다.
공개 수동 동기화 API/관리 설정 페이지는 제공하지 않는다. 일반 사용자가 수집을 반복 요청하거나 출처를 바꿀 수 없다.
Mac/앱이04:00에 꺼져 있으면 그 시각 배치를 수행하지 못한다. 재부팅·절전 방지·서비스 자동 등록은 이 작업에서 변경하지 않았다.

검증된 preview archive를 만드는 명령:

```sh
./scripts/gradle.sh --init-script scripts/preview.init.gradle test bootJar
node --test src/test/js/*.test.cjs
python3 -m unittest discover -s src/test/python -v
```

출력은 `build/libs/university-life-platform-ui-preview.jar`다. 기존 공개 실행 JAR는 교체하지 않는다.
로컬 미리보기는 `http://localhost:18371`, 별도 `data/university-calendar-preview`에 유지한다.
공개 반영 전에는 이 새 JAR로 운영 서버를 재시작하지 않는다. 승인 시 기존 실행 방식/SMTP/보안 public 프로필을 유지하고 첫 수집을 한 번 실행한다.

## 화면과 향후 공급자 추가

`/calendar?month=YYYY-MM&filter=all|school|personal|assignment|exam|team|course`.
개인 일정/과제/시험, 등록 요일의 수업, 본인이 소속된 팀의 마감/작업, 선택한 학교 공식 일정을 합친다.
기간 종료일은 포함한다. 수업의 학기별 종료일 기능은 아직 없으므로 등록 요일을 반복 표시함을 안내한다.
학교 상태·출처·마지막 정상 동기화를 표시하고 미지원 학교는 원문/수동 등록으로 안내한다.

새 학교를 붙일 때:

1. 공식 출처/robots/조건/응답을 검증하고 자료·날짜·해시 기록.
2. 출처별 Provider와 고정 URL allowlist를 추가. 학교마다 Controller/테이블을 만들지 않는다.
3. 원천 날짜/기간/ID 규칙을 문서화하고 정상/연도 경계/중복/구조 변경 fixture 테스트 작성.
4. 실제 서버측 수집과 출처 일치 검증 후 활성화. 검증 전은 PENDING/MANUAL_ONLY 유지.
5. 한 학교의 기존 공급자 교체는 같은 sourceIdentifier/데이터 이관을 검토하고 무작정 새 출처를 중복 활성화하지 않는다.

남은 범위: 제목 변경·취소의 관리 도구, 직접 REST/ICS/파일 공급자, 장기 운영·백업 복원 훈련.

추가 연동 출처와 검증: [서울대](SNU_CALENDAR_SOURCE.md), [고려대](KOREA_CALENDAR_SOURCE.md), [실행 검증](SNU_KOREA_VERIFICATION.md).
