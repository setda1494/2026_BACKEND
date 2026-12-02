# JWT API 및 3레이어 보완 검증 (2026-12-02)

사용자 요청: 기존 세션 로그인 유지 + JWT 로그인 API 추가. 운영에 배포하고 공개 HTTPS에서 세션·JWT 인증을 확인했다.

## 변경 범위

- DashboardController의 작업·팀원 Repository 직접 조회를 TeamService.dashboardTasks로 이동.
- Spring Security OAuth2 Resource Server 의존성 추가. 소셜 로그인·OAuth 인가 서버는 추가하지 않음.
- JwtApiSecurityConfig, JwtLoginService, TokenAuthController 신규.
- POST /api/auth/login, GET /api/auth/me, POST /api/auth/logout 신규.
- 기존 화면 세션·CSRF·SSE·DB 스키마·운영 설정 유지.

## 검증

운영 프로젝트와 분리된 작업 디렉터리에서 컴파일하고, MockMvc 및 테스트 전용 메모리 H2를 사용했다. 운영 DB로 테스트하지 않았다.

| 테스트 클래스 | 테스트 수 | 실패/오류 |
|---|---:|---:|
| DashboardLayeringTest | 2 | 0 |
| JwtApiTest | 7 | 0 |
| JwtLifetimeTest | 1 | 0 |
| PlatformIntegrationTest | 18 | 0 |
| AccountRecoveryTest | 10 | 0 |
| CalendarFeedSecurityTest | 5 | 0 |
| 합계 | 43 | 0 |

발급과 Bearer 인증, 쿠키·세션으로 JWT 전용 경로 우회 금지, 잘못된 비밀번호·변조 거절, JWT 로그아웃, 계정 자격 버전 변경, 만료·재시작 무효화, 기존 화면 세션과 CSRF를 검증했다. 대시보드 조회의 오늘·지난 마감/미완료/현재 팀 소속 조건을 검증했다. 모든 웹 Controller의 Repository 필드 의존 부재를 검사했으며 이것이 전체 아키텍처의 형식적 증명을 뜻하지는 않는다.

## 남은 운영 범위

- 운영 배포·재시작 후 기존 검증 계정으로 공개 HTTPS 세션·JWT 인증을 확인했다. 운영 비밀번호 변경·만료 실험과 업무 CRUD E2E는 수행하지 않았다.
- 키는 프로세스 메모리에 생성하므로 재시작 시 이전 JWT는 무효이다. 다중 서버 키 공유나 지속 키 저장·회전은 별도 운영 설계가 필요하다.
- JWT 만료는 15분이며 갱신 토큰은 없다. 만료 후 다시 로그인한다.
- 폐기 목록과 요청 제한 목록은 프로세스 메모리 범위이다. 신뢰할 프록시 주소 정책은 배포 시 따로 검토한다.
- PowerPoint 앱은 미설치 상태이므로 앱 직접 검수는 하지 않았다. PPT 렌더·구조·노트와 공유 문서의 한글·배치를 검수했다.


## 최신 운영 확인 (2026-12-02 KST)

운영 배포 및 공개 HTTPS 세션·JWT 인증 검증을 완료했다. 이전의 로컬 단계 검증 기록 이후 **전체 격리 테스트 161개**를 실행하여 모두 통과했다. 구체적인 응답 상태, 백업 및 미검증 범위는 [운영 인증 검증 결과](PRODUCTION_AUTH_VERIFICATION.md)를 기준으로 설명한다. 초기 선택 테스트 43개 기록은 당시 범위이며 전체 테스트 수를 뜻하지 않는다.
