# 2인 팀 역할과 남은 작업

현재 MVP의 양쪽 담당 기능은 구현되어 있다. 아래 분담은 코드 설명과 후속 개발 기준이다.

| 담당 | 코드와 화면 | 후속 과제 |
|---|---|---|
| A | config/SecurityConfig, AccountService, AuthController, PlannerService, PlannerController; 인증·수업·과제·시험·학사 일정 | 비밀번호 변경/재설정·이메일 검증, 학기·반복 예외, 폼별 입력 오류 표시 개선 |
| B | TeamService, TeamController, DashboardController; 개인 할 일·팀·대시보드 | 팀장 위임, 작업/개인 일정 검색·필터·페이지네이션, 팀 작업 마감 강조 |
| 공동 | domain/, Forms, Views, 공통 Mustache·CSS, 통합 테스트 | MySQL/Flyway, 동시 수정 충돌 정책, 브라우저 회귀 테스트, 발표 리허설 |

개인 할 일은 WorkItem/PlannerService를 과제와 공유하므로 A/B가 해당 파일을 동시에 수정하지 않는다.
공통 모델/API 변경은 먼저 합의하고 한 명만 작성한다.

## 6주 일정
1주차 요구사항·모델·부트스트랩 / 2주차 인증·개인 CRUD / 3주차 팀 기능 /
4주차 통합 대시보드·UI / 5주차 권한·오류·DB 검증 / 6주차 발표·시연·문서.
이번 세션 MVP는 1–4주차 기능의 출발점을 제공하며, 수업 요구사항 최종 승인을 대신하지 않는다.

## Git
`main`: 리뷰를 통과한 안정 코드. `feature/auth`, `feature/planner`, `feature/team`, `feature/dashboard` 등에서 작업.
담당자 구현 → test/bootJar → 상대 팀원 코드 리뷰 → 로컬/PR 병합. 미검증 코드를 main에 직접 작성하지 않는다.
초기 구현은 `codex/university-mvp`에 있으나 아직 커밋·원격·push·PR은 없다.
실제 계정/비밀번호·DB·도구·스크린샷·로그는 추적하지 않는다.

## 확장 기능 유지보수
B: NotificationService/NotificationController/ChatService/ChatStreams/ChatController와 알림·채팅 화면.
공동: OllamaClient/RecommendationService와 AI 화면, 출력 검증 및 로컬 모델 가용성 확인.
A: 후속 계정 복구에 필요한 본인 확인·메일 발송 설계. 외부 서비스/계정 연결은 별도 결정.
