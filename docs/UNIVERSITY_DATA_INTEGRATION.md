# 대학 목록·필터·DB 캐시

## 원천과 이용 범위

- 공식 페이지: <https://www.data.go.kr/data/15107736/standard.do> (전국대학및전문대학정보표준데이터).
- 무료 공개 `https://www.data.go.kr/download/standard.json` 다운로드를 사용한다. `api.data.go.kr`/GW REST나 실시간 대학 운영상태 API가 아니다. 다운로드에는 인증키가 필요하지 않았다.
- 고정 전체 URL과 원천 필드/행별 대응은 `docs/catalog/university-catalog-provenance.json`에 있다. `UNIV_SE_NM`의 `대학` → `UNIV`, `전문대학` → `COLLEGE`. 이름의 `대학교` 접미사로 유형을 추정하지 않는다. `대학원`은 선택 목록에서 제외한다.
- 2026-11-09 UTC 작업 중 공식 URL 재다운로드: 전체 1,995행, 대학 262캠퍼스·전문대학 180캠퍼스·대학원 1,553행. 원천 기준연도 2025, 기준일 2026-03-18. 과거 기관도 포함될 수 있으므로 현재 운영 여부·폐교 여부를 추정하지 않는다.
- 원본 목록의 학교별 학사일정 자동 연동을 보장하지 않는다. 기존 4교 Provider/상태와 별도다. `INSTT_CODE`는 제공기관 코드이므로 학교 공식 코드로 복사하지 않는다.
- 공식 페이지의 Schema.org Dataset 메타데이터를 직접 확인했다: `isAccessibleForFree=true`, 제공기관 한국대학교육협의회, 수정일 2026-03-19, license URL은 <https://www.data.go.kr/ugs/selectPortalPolicyView.do>다. CC BY/공공누리 특정 유형이라고 추정하지 않는다. 표준데이터 REST 요청주소는 `https://api.data.go.kr/openapi/tn_pubr_public_univ_info_api`이며 별도 활용신청 경로가 있다. 본 구현은 그 REST 서비스를 호출하지 않는다. 외부 연결 결과와 자동 테스트 결과는 구분한다.

## 검색·선택

`GET /api/universities?q=연세&region=서울특별시&schoolType=UNIV`

`q` 단독 호출은 그대로 동작한다. 선택적 `region`은 공식 17개 광역단체 전체 이름, `schoolType`은 `UNIV`/`COLLEGE`만 받으며 빈 값은 전체다. 잘못된 필터는 400이다. 검색은 학교명·캠퍼스·지역에 대해 최대 30행으로 제한한다. 결과의 기존 필드에 nullable `schoolType`이 추가된다.

회원가입/프로필의 공통 선택기에 지역·유형 필터를 제공한다. 변경할 때 이전 요청을 취소하고 sequence로 늦은 응답을 무시한다. 이미 선택한 학교는 필터 결과에 없어도 별도 옵션으로 유지된다. 제출은 기존 `universityId`와 서버 DB 검증을 재사용한다. 이름이 같더라도 캠퍼스별 ID를 구분한다.

## 기본 실행과 제한된 운영자 갱신

기본값은 `app.university.refresh-on-startup=false`다. 공개 조회/회원가입/개별 검색에서는 외부 호출이 없다. 기본 실행은 bundled CSV에 없는 DB 행만 삽입하고 기존 행의 null 유형만 보충한다. 재시작으로 DB의 갱신된 이름·홈페이지·캠퍼스를 bundled 값으로 덮어쓰지 않는다. nullable `school_type`은 기존 H2의 Hibernate schema update 경로와 호환된다.

운영자가 **자신이 관리하는 해당 서버**를 기동할 때 명시적으로 `APP_UNIVERSITY_REFRESH_ON_STARTUP=true`를 전달하면 한 번만 공식 고정 URL을 조회해 DB에 반영한다. 설정 자체는 외부 연결을 허용하는 운영 선택이다. 이 작업에서는 운영 서버/DB에 적용하지 않았다. cron·스케줄러·자동 주기 갱신·관리자 공개 쓰기 API는 추가하지 않았다.

연결 제한 5초, 응답 read timeout 15초, 최대 8MiB, HTTP 200 필수, redirect 금지다. 임의 URL 설정·인증키는 받지 않는다. 모든 행을 파싱한 뒤 원천 타입/필수 필드/17개 지역/중복 key/400~1,000개 대상캠퍼스를 검사하고 트랜잭션 안에서 일괄 upsert한다. 고정 다운로드가 지정한 전체 1,995행과 일치해야 하므로 부분 응답은 거부한다. **원천 전체 행수가 바뀌면 공식 페이지를 재확인하고 URL의 totalCount 및 기대 행수를 함께 수정한 후 운영자가 다시 실행해야 한다.** 보수적인 중단은 기존 정상 캐시를 보존하기 위한 제한이다.

네트워크/파싱/완전성 검증 실패는 기존 캐시를 보존하고 경고 로그만 남긴다. DB 반영 오류는 트랜잭션 전체 rollback 및 시작 실패로 드러난다. 원천에 사라진 기존 학교는 삭제하지 않는다. 폐교로 간주하거나 사용자의 FK를 변경하지 않는다.

catalogKey는 기존 `SHA-256(원천학교명|본분교|지역)`의 24자리 prefix다. 기존 4교 연동 key와 캠퍼스 표시명·Provider URL·상태를 유지한다. 같은 key의 ID는 upsert 중 유지된다. 원천 학교명/지역/본분교가 바뀌면 다른 key로 인식될 수 있으므로 기존 행은 보존되며 자동 병합하지 않는다.

## 검증 자료

`UniversityCatalogRefreshTest`는 공식 유형/지역 필터, 기존 검색 호환, 재기동 덮어쓰기 방지, 정상 전체 upsert 후 ID/Provider 보존, 잘못된 JSON/부분 데이터/중복 거부를 검사한다. `src/test/resources/catalog/official-fields.json`은 위 공식 다운로드의 실제 1,995행에서 사용 필드만 발췌한 읽기 전용 fixture이며 라이브 API 테스트가 아니다. `node scripts/university-selector-check.cjs`는 필터 전달·취소·이전 응답 무시·선택 유지 회귀를 검사한다. JS는 사용자 문자열을 `Option`으로 렌더링한다.
