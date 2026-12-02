# 대학 데이터와 공식 학사일정 출처 검증

2026-11-08~09에 해당 프로젝트 개발 범위에서 공개 HTTPS 응답을 한정 조회했다. 인증키 등록, 로그인, CAPTCHA 우회, 유료 API, 학사 개인정보 수집은 수행하지 않았다. 원본 응답·요청 방식·캡처 시각·SHA-256은 `src/test/resources/calendar-fixtures/PROVENANCE.json`에 있다. 원본 fixture는 네트워크 테스트를 대신하는 파서 회귀 테스트 자료이며, fixture 테스트 통과만으로 운영 자동 동기화 성공을 주장하지 않는다.

## 대학 검색 데이터

요청된 [한국대학교육협의회 대학 및 전문대학정보 GW](https://www.data.go.kr/data/15158665/openapi.do)는 무료 REST/XML API다. 공식 메타데이터의 기본 주소는 `https://apis.data.go.kr/B340014/SchoolInfoService`이며 필수 요청 항목은 `serviceKey`, `svyYr`, `schlKrnNm`, 선택 항목은 `pageNo`, `numOfRows`, `schlId`다. 해당 기본 주소를 인증키 없이 조회한 결과 HTTP 400이었다. 정상 API 학교 목록 응답은 검증하지 않았고, 이 API가 학사일정을 준다고 가정하지 않았다. 이용허락범위는 포털상 제한 없음이다.

대체 공식 원천인 [전국대학및전문대학정보표준데이터](https://www.data.go.kr/data/15107736/standard.do)는 공개 다운로드를 제공한다. 화면 HTML에는 처음 500건만 노출되어 이 HTML만으로 전국 목록을 만들면 안 된다. 사이트가 실제 사용하는 `StdDownloadManager` JavaScript의 공개 다운로드 흐름을 그대로 확인했다.

1. `GET https://www.data.go.kr/download/columList.json?pk=15107736&ext=JSON`
2. 반환 `tableVO.colNmList`, `tableVO.svcTableNm`을 그대로 사용해 `GET /download/standard.json?publicDataPk=15107736&colNmList=...&svcTableNm=...&perPage=10000&page=1` 호출. 정확한 URL은 provenance에 보관했다.

두 요청 모두 HTTP 200이었고 key·로그인·CAPTCHA를 요구하지 않았다. 실제 응답은 JSON 배열 1,995행이다. `UNIV_SE_NM` 기준 대학 262행, 전문대학 180행, 대학원 1,553행이었다. 기준연도는 2025, 대부분 데이터기준일은 2026-03-18이다. 442개 학부 원천 행은 중복 정리 전 개수이고, 현존하는 모든 캠퍼스의 완전성 또는 실시간 최신성을 보증하지 않는다. `INSTT_CODE`는 제공기관 코드이며 개별 학교 고유 코드로 쓰면 안 된다. 지역·본분교·학교명·홈페이지를 조합한 내부 catalogKey와 실제 공식 코드를 구분한다. 빈 홈페이지·원천 중복·공식 코드 부재는 원천 한계다. 공공데이터포털 robots에는 이 다운로드와 상세 페이지에 대한 일반 사용자 에이전트 금지 규칙이 없었다. 포털에 문서화된 다운로드 한도를 넘어 반복 조회하지 않았다.

## 2026-11-10 후속 검증 및 구현 상태

서울대·고려대의 초기 보류 원인을 해소해 Provider를 추가했다. 분리된 로컬 서버에서 실제 공식 수집과 달력 표시를 검증한 뒤, 사용자 승인으로2026-11-10 07:19 KST 공개 반영했다. 공개 서버에서도 두 학교가 ACTIVE다. 아래 두 학교 보류 기록은 최초 조사 당시 결과다. 최신 출처는 [서울대](SNU_CALENDAR_SOURCE.md)와 [고려대](KOREA_CALENDAR_SOURCE.md), 배포 검증은 [추가 연동 검증](SNU_KOREA_VERIFICATION.md)을 따른다. TLS 검증이나 접근 제어를 우회하지 않았다.

## 최초 자동 연동 조사 기록

|학교|공식 안내 페이지|검증한 연간 조회 endpoint|응답/범위|결정|
|---|---|---|---|---|
|동양미래대학교|https://www.dongyang.ac.kr/dongyang/71/subview.do|POST https://www.dongyang.ac.kr/haksaSchdule/dongyang/yearSchdul.do `kind=&year=2025`|HTML, 2025년3월~2026년2월; 기본2026 페이지126건|Provider 구현, 매 동기화 robots 재확인|
|연세대학교 신촌|https://www.yonsei.ac.kr/sc/272/subview.do|POST https://www.yonsei.ac.kr/schdulMng/sc/28/yearSchdul.do `kind=&year=2026`|HTML,2026년1~12월,91표시행/86중복제거 일정|Provider 구현, 매 동기화 robots 재확인|
|고려대학교 서울|https://www.korea.ac.kr/ko/461/subview.do|POST https://www.korea.ac.kr/schdulMng/ko/5/yearSchdul.do `kind=&year=2026&schdulType=YEAR`|HTML,68행,시작일만 확인됨|PENDING 유지, 기간 정확성 추가 확인 필요|
|서울대학교|https://www.snu.ac.kr/education/resources/calendar|미확정|robots HTTPS 조회 TLS EOF 오류, 브라우징 도구도 응답 획득 실패|PENDING 유지, 정책/본문 검증 전 수집 비활성|

### 정책 확인

동양미래대학교 robots는 `User-agent: * / Allow: /`다. 연세대학교 robots의 금지 경로 `/guide/`, `/ytop/`, `/dev_sc/`, `/dev_wj/`, `/dev_en_sc/`, `/dev_en_wj/`, `/en_sc/contents_zh/`, `/sites/en_sc/contents_zh/`는 위 공개 학사일정과 조회 endpoint에 해당하지 않는다. 고려대학교 robots는 관리자와 로그인 경로를 금지하고 위 공개 학사일정은 금지하지 않았다. 고려대 별도 학사팀 도메인 `registrar.korea.ac.kr/robots.txt`는 Allow:/였으나 상세 일정 본문/기간 검증을 완료하지 않았다.

대학 사이트는 일반 저작권 표시가 있고 공공데이터와 같은 포괄적인 재이용 라이선스를 확인한 것은 아니다. robots 통과는 해당 경로의 자동 요청 허용 신호이며 재배포 권리 보증이 아니다. 앱은 학사일정 사실 정보만 정규화하고 공식 출처 링크를 표시한다. 별도 금지·접근 제한·정책 변경이 확인되면 비활성화하고 기존 정상 데이터를 보존한다. 이 조사에서 확인한 범위를 넘어 수집 허가를 주장하지 않는다.

### 동양미래대학교 파싱 계약

공식 페이지의 `#year`는 학년도다. 실제 `.scheList dl dt`는 `03.06 (금) ~ 03.09 (월)`, `dd`는 제목을 제공한다. **monthArea20261 및 월별 표 제목은 실제 일자와 두 달 어긋나므로 신뢰하지 않는다.** 전체 HTML 뒤쪽 `jf_chk_cal_class('2026.03.06','2026.03.09')` 목록이 동일 순서의 완전한 시작·종료일을 제공한다. 2026 fixture의 제목126개와 날짜쌍126개의 개수를 확인하고 각 행의 표시 월/일과 스크립트 월/일 일치도 검증한다. 불일치·연도 불일치·0건·구조 변경은 동기화 실패다. JavaScript를 실행하지 않는다.

예: `[2026학년도 1학기] 개강`은 2026-03-03이다. 겨울방학은 2026-12-12~2027-02-28이다. 2026학년도 1~2월 표시 일정은 2027년이며, 같은 달로 된 페이지 헤더를 따라 2026년으로 만들면 안 된다. 달력연도2026의1~2월을 얻으려면2025학년도 응답도 요청한다. 한 번에 최대2개 학년도만 수집한다. 수집한 학년도 전체를 캐시하므로 2026년 연간 동기화 시 2025년3월~2027년2월을 보존한다. 화면은 요청 기간으로 조회하며, 이듬해 학년도 아직 미공개여도 기존 캐시의 1~2월 일정은 유지한다.

### 연세대학교 파싱 계약

기본 페이지는 현재 반기만 보이므로 전체 년간 endpoint를 사용한다. `#year=2026`, `#timeTableList .desc dl dt`는 `03-30 (Mon) ~ 04 (Sat)`처럼 시작 월·일과 종료 일을 주고 `dd`는 제목이다. 종료 일이 시작 일보다 작으면 다음 달로 이동한다. 같은 항목이 시작 월과 종료 월 블록에 중복되므로 시작 월은 `dt`의 월을 사용하고 제목+시작+종료를 기준으로 중복 제거한다.

예: 고난주간은2026-03-30~04-04이며3월/4월 블록에 반복된다. `2027-1학기 재입학 신청`의2026-11-23~12-04를 제목 속2027년도라고 재해석하면 안 된다.12월말에서 다음 해1월까지는 같은 규칙으로 처리한다. 예상하지 못한 날짜 형식은 실패 처리한다.

### 고려대학교 제한

공식 연간 HTML68행에는 `02-02 (Mon) 휴·복학 신청` 등의 시작 일자만 있고 종료 일자/기간이 없다. 공식 페이지 JavaScript가 사용하는 `schdulType=YEAR`도 제공해 확인했으나 동일했다. 이를 하루짜리 기간 일정으로 보장하거나 지원 완료로 표시하지 않는다. 상세/월별 데이터에서 실제 종료일을 검증한 다음 Provider를 추가한다.

## 구현 및 검증 경계

외부 요청은 서버측 고정 endpoint 목록만 사용한다. 사용자 또는 DB의 임의 URL을 요청하지 않는다. 리다이렉트 차단, HTTPS·공개 주소 확인, 연결8초/요청20초 제한,응답2MB 제한, robots 사전 확인을 적용한다. robots의 비정상 HTML/빈 응답도 수집 실패다. 일정 없음/파싱 실패는 기존 일정 삭제 근거가 아니다.

외부키는 `원천연도:SHA-256(provider+원천연도+정규화제목+동일제목발생순번)`이다. 동일 제목의 항목 수 변화는 실제로 가져온 원천연도별로 비교하며, 이번 수집 대상이 아닌 과거/미래 학년도는 비교에서 제외한다. 구버전의 연도 접두사 없는 해시는 새 키의 해시 부분으로 동일 행을 찾아 키만 갱신한다. 전체 학년도 캐시로 확장할 때 기존 반복 항목의 날짜가 모두 그대로인 경우에만 추가 항목을 허용하며, 기존 키를 안전하게 대응할 수 없으면 이전 데이터를 보존하고 실패 처리한다. 날짜만 이동한 항목은 업데이트된다. 원천에 공식 안정적 항목 ID가 노출되지 않아 제목 자체 변경 또는 동일 제목 항목 순서 재배치는 완벽하게 연결할 수 없다. 이 경우 기존 항목을 자동 일괄 삭제하지 않으며 관리자 확인이 필요하다.

### 연도 경계 회귀 검증

`./scripts/gradle.sh test --tests kr.ac.unilife.calendar.OfficialCalendarProviderTest --tests kr.ac.unilife.calendar.CalendarSyncTest --console=plain` 실행 성공. 두 테스트 클래스 총18개에서 실패0건이다. 실제 원본 fixture 기반으로 다음해2월 캐시 보존, 원천연도별 반복제목 격리, 기존 해시 키의 동일 행 전환, 날짜 이동 업데이트, 불명확한 반복 항목 삭제 및 미대응 legacy 보존을 검증했다. DB를 사용하는 검증은 격리된 H2 메모리 테스트이며 운영 DB를 변경하지 않았다.
