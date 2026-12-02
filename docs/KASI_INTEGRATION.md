# 한국천문연구원 특일정보 연동

구현 상태: **IMPLEMENTED**, 실제 인증키를 사용한 공식 일정 수집은 **BLOCKED / 미검증**. 키 없는 기본 실행은 정상이며 공식 일정 대신 임의 예시를 표시하지 않는다. 환경변수의 실제 값은 읽거나 출력하지 않았다. 테스트 fixture는 공식 응답 구조를 따르는 합성 자료이며 실제 API 연결 증거가 아니다.

## 공식 출처와 무료 범위

[공공데이터포털 한국천문연구원 특일 정보](https://www.data.go.kr/data/15012690/openapi.do)의 공개 메타데이터에서 이용료 **무료**, **이용허락범위 제한 없음**을 확인했다. 개발계정 기본 트래픽은 포털 표기10,000이며 실제 할당은 활용신청 계정에서 확인한다. 포털의 참고문서와 기능별 명세가 최종 기준이다.

고정 서비스 주소는 `https://apis.data.go.kr/B090041/openapi/service/SpcdeInfoService`이다. 공휴일 `getRestDeInfo`, 국경일 `getHoliDeInfo`, 기념일 `getAnniversaryInfo`를 모두 연도별로 조회한다. 절기/잡절은 포함하지 않는다. `getHoliDeInfo`와 `getRestDeInfo`는 포털 기능 선택의24869/24868 상세 명세를 별도로 조회해 HTTPS 주소를 확인했고, 기념일은 저장된 `output/api-integration/kasi-official.html`의 명세를 확인했다. 공개 명세 확인과 인증된 실제 응답 수집은 구분한다.

## 설정

키 발급 후에는 `python3 scripts/configure-access.py --kasi`로 입력한다. getpass가 화면 입력을 숨기고 Git 제외 `.runtime/kasi-key`에0600권한으로 원자 저장한다. 실제 키를 명령 인수나 채팅에 넣지 않는다. `scripts/run-configured.py`는 이 파일을 검사한 뒤 KASI_SERVICE_KEY 환경변수로만 전달한다. 이 설정 자체가 서버 재시작/공개 배포/공식 수집 성공을 의미하지 않는다. 분리 preview 실제 수집 검증은 별도로 수행한다.

|환경변수|기본값|용도|
|---|---|---|
|`KASI_SERVICE_KEY`|없음|서버 프로세스 환경에서만 제공하는 무료 활용신청 인증키|
|`HOLIDAYS_MOCK_ENABLED`|`false`|명시적 예시 모드. 모든 이벤트와 상태에 예시 표시|
|`HOLIDAYS_SYNC_ENABLED`|`true`|매일04:15 Asia/Seoul 동기화 및 startup 동기화 허용|
|`HOLIDAYS_SYNC_ON_STARTUP`|`false`|기동 시 한국시간 올해와 내년 캐시 수집|

대응 Spring 속성은 `app.holidays.service-key`, `app.holidays.mock-enabled`, `app.holidays.sync-enabled`, `app.holidays.sync-on-startup`이다. 환경변수와 기본값은 코드의 `@Value`에 선언되어 있다. `.env.example`은 이름 설명용이며 Spring이 자동으로 `.env`를 읽지는 않는다. 실제 값은 Git, 채팅, 브라우저 요청/응답에 넣지 않는다. 디코딩 키와 포털 percent-encoded 키를 한 번만 인코딩해 전달한다.

매일 또는 명시적 startup 동기화는 올해와 내년만 수집한다. 그 외 연도는 서버 내부 `syncYear(year)` 호출 확장 지점만 있으며 HTTP 수집 endpoint는 없다. 허용 연도는1900~2100이다. 키가 없으면 네트워크 요청과 쓰기를 생략한다. 예시 모드에서는 키나 공식 서버 호출을 사용하지 않는다.

## 저장·오류 처리

- 공용 `holiday_year_cache` 테이블의 기본키는 `KASI:연도` 또는 `MOCK:연도`이다. 회원마다 중복 저장하지 않으며 두 원천을 섞어 조회하지 않는다.
- 세 분류의 모든 페이지와 날짜/이름/휴일 필드/정상 코드/총건수/페이지번호가 검증된 뒤 연도 JSON snapshot 하나를 별도 짧은 DB transaction으로 교체한다. 원격 통신 중 DB transaction을 열지 않는다. 다른 연도는 독립 처리한다.
- 날짜+이름이 같으면 안정적 ID로 합치고 휴일 여부는 OR, 분류는 중복 없는 목록으로 합친다. 날짜가 같아도 이름이 다르면 유지한다. 기념일을 일괄 휴일로 취급하지 않는다.
- 각 응답 최대1MiB, 페이지당100건, 분류당 최대20페이지/2,000건, 요청 전체 최대8초. redirect를 따라가지 않고 고정 HTTPS 원천만 사용한다. 외부 XML entity/DTD/XInclude를 차단한다. XML과 JSON을 모두 읽는다.
- 실패하면 기존 연도 snapshot을 그대로 둔다. 예외 메시지·원인·원격 응답·키 포함 URL은 저장/로그/상태에 노출하지 않는다. 예시 캐시는 실제 캐시를 덮어쓰지 않는다.
- `events(from,to)`는 양끝 날짜를 포함한 DB 조회이며 외부 호출하지 않는다. UI의 exclusive 종료일은 호출자가 하루 차감한다. JSON 직렬화된 날짜는 한국 달력의 종일 날짜다.

`status()`는 `status`, `label`, `mock`, `available`, `stale`, `lastError`, 연도별 시도 상태를 반환한다. 키 없음은 `BLOCKED`, 첫 수집 대기 또는 갱신 실패는 `IMPLEMENTED`, 실제 정상 수집 후는 `VERIFIED`, 명시적 예시는 `MOCK`이다. 갱신/캐시 검증 실패는 `stale:true`와 안전한 고정 오류 문구로 구분한다. `available`은 해당 원천의 snapshot 존재 여부이며 요청한 모든 연도의 완전성을 보장하는 플래그는 아니다. 재기동 시 이전 실연동 성공을 새 실제 실행으로 가장하지 않는다.

## 검증과 남은 범위

후속 실제 검증: 사용자가 키 입력을 완료한 뒤 공식3개 분류를 실제 수집했다.2026년103개/2027년137개 통합 항목을 분리 DB에 저장하고 대체공휴일·공식출처·PC/모바일을 확인했다. 현재 preview는 Mock OFF/VERIFIED다. 초기 미연결 기록과 구분하며 최신 결과는 [KASI_LIVE_VERIFICATION.md](KASI_LIVE_VERIFICATION.md)를 따른다. 공개 배포/차기 스케줄 도달 관찰은 미수행이다.

검증 명령: `./gradlew test --tests 'kr.ac.unilife.holiday.*'`. XML/JSON fixture 파싱, XXE/잘못된 날짜/실패 응답/초과 응답 거부, 세 분류와 페이지 수집, 총건수 변경/부분 응답 실패, 키 없는 읽기, 날짜+이름 중복 통합, 실패 시 기존 캐시 유지, MOCK/KASI 격리, 연도 snapshot 교체, startup/schedule 범위를 포함한다. 실행 결과는 주 작업자의 통합 검증 보고를 기준으로 한다.

실제 인증키 발급·할당량 확인·공식 서버 성공 응답·장기 스케줄 실행·운영 DB migration/배포는 수행하지 않았다. Spring JPA schema 생성은 기존 앱 설정을 따르며 새 테이블의 운영 적용은 별도 작업이다. 단일 앱 프로세스 내 수집을 직렬화하며 여러 서버의 분산 스케줄 잠금은 현재 범위에 포함하지 않는다.
