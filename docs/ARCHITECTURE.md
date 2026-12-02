# 구조

Java 21 / Spring Boot 3.5.16 / Gradle 8.14.3 / Mustache / Spring Security 세션 / JPA / H2.
[공식 호환 요구사항](https://docs.spring.io/spring-boot/3.5/system-requirements.html)을 확인하고 Maven Central에 실제 게시된 3.5.16을 선택했다.
최신 메이저 도입보다 수업의 Spring MVC/JPA 구조와의 연속성을 우선했다.

`domain/`: 엔티티·저장소, `service/`: 트랜잭션과 권한·검증, `web/`: 폼과 MVC 화면 모델,
`config/`: Security·시간대. Lombok·SPA 없음. 외부 학사/날씨/특일정보와 로컬 AI 연동 및 상태는 API_STATUS.md를 따른다.

개인 리소스는 (id, owner.id)로 조회한다. 팀 리소스는 매 요청 소속 검증 후 접근한다.
초대 코드는 공유받은 사용자가 가입하는 수단이다. 소속 화면에서만 노출하고 URL에는 넣지 않는다.
팀 생성자는 팀장으로 팀 정보 수정·삭제·멤버 제거를 담당한다. 팀원은 공동 작업 CRUD 가능.
담당자는 현재 팀원만 허용한다. 탈퇴·제거 시 작업 담당을 해제한다.
수업 삭제 시 연결 과제의 수업만 해제하고 과제를 보존한다.

모든 변경은 CSRF 토큰을 사용하는 POST. 비밀번호 BCrypt, HTML 자동 이스케이프,
요청 입력 DTO 검증, 에러 화면. 테스트는 실제 Spring/H2/MockMvc 사용.
기본 서버는 127.0.0.1:8080, 일정 기준 시간대 Asia/Seoul (APP_ZONE으로 변경).
H2 파일은 data/에만 저장, 테스트 메모리 DB는 분리한다. H2 콘솔은 열지 않는다.
MySQL 전환 시 JDBC 드라이버, 연결 환경변수, Flyway 마이그레이션 도입이 필요하다.
`ddl-auto=update`는 로컬 MVP 한정이며 배포 설계는 미완료다.

## 후순위 확장
NotificationService는 개인 마감/현재 소속 팀 작업을 계산하며 NotificationReceipt에 읽음 키를 저장한다.
동시 읽음 처리는 사용자 행 잠금으로 멱등 처리한다. 업무 데이터 수정 트리거를 복제하지 않는다.
ChatService는 TeamService의 소속/팀 행 잠금을 재사용한다. ChatMessage를 커밋한 뒤 응답하고,
ChatStreams가 약 1초마다 읽어 SSE로 전달한다. 매 회차 세션과 소속을 확인한다.
연결은 25초 후 자동 재연결, Last-Event-ID 커서와 50개 배치로 재전송한다.
폴링 타이머는 이 앱의 수명 안에서만 실행하며 종료 시 해제한다. 별도 상주 서비스/브로커는 없다.
RecommendationService는 본인 미완료 일정 최대 15개를 추린 뒤 트랜잭션 밖에서 OllamaClient를 호출한다.
Java HttpClient, 루프백 주소·고정 로컬 모델만 허용하며 리다이렉트/클라우드 전환/자동 모델 설치는 하지 않는다.
JSON 출력의 일정 ID·중복·문자열 길이·시간을 검증하고 Mustache로 이스케이프한다.
추천이 일정을 변경하거나 도구/코드/명령을 실행하는 경로는 없다.

## 계정 복구
AccountRecovery는 사용자당 하나이며 복구 코드/메일 토큰 해시와 만료를 저장한다.
RecoveryService는 사용자 행 잠금과 엔티티 refresh로 동시에 같은 코드를 두 번 사용하는 것을 막는다.
RecoveryMailer는 용량 제한 큐에서 SMTP 발송, 실패한 전달의 일치하는 토큰만 무효화한다.
CredentialVersionFilter/채팅 폴링은 AppUser.credentialVersion으로 비밀번호 변경 전 세션을 거부한다.
AccountPrincipal은 비밀번호 검증에 사용한 스냅샷의 버전을 보관해 인증/재설정 경쟁을 차단한다.
public 프로필은 루프백 Tunnel에서 온 전달 헤더만 신뢰하고 Secure 쿠키·고정 HTTPS 링크를 사용한다.
