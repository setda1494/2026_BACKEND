# 도구·인증 방식·라이브러리 (2026-12-02)

도구는 개발·실행·검증을 돕는 프로그램이고, 라이브러리는 앱 코드가 사용하는 기능 묶음이다. 버전은 실제 실행 파일, build.gradle, 운영 JAR의 BOOT-INF/lib 파일 이름에서 확인했다. 사용 여부를 확인하지 못한 IDE·DB 관리 도구는 사용했다고 기재하지 않는다.

## 도구와 실행 환경

| 항목 | 실제 버전 | 역할·근거 |
|---|---|---|
| Java / Zulu | 21.0.13.0.3 | 운영 JVM의 java -version. 소스 기준은 Java 21 |
| Gradle | 8.14.3 | 테스트·의존성·bootJar, Gradle wrapper |
| Spring Boot | 3.5.16 | build.gradle 플러그인·웹 앱 구성 |
| 내장 Tomcat | 10.1.55 | 운영 JAR의 tomcat-embed-core |
| Postman Desktop | 12.39.2 | 실제 앱 가져오기와 15개 요청 시연·30개 테스트 통과 |
| cloudflared | 2026.10.7 | scripts/run-tunnel.py의 프로젝트 전용 실행 파일, HTTPS 터널 |
| launchd | macOS 내장 | 기존 Campus 앱·터널 LaunchAgent, 사용자 로그인 자동 실행. 재부팅 실험은 별도 |

## 인증 기술 구분

| 구분 | Campus 실제 구현 |
|---|---|
| 웹 로그인 | Spring Security 폼 POST /login, 서버 세션, JSESSIONID 쿠키, CSRF 유지 |
| API 로그인 | POST /api/auth/login JSON, Bearer JWT, 별도 stateless 체인 |
| 비밀번호 검증 | BCryptPasswordEncoder. BCrypt는 토큰이나 로그인 방식이 아닌 비밀번호 해시 검증 기술 |
| 토큰 서명 | RS256, 프로세스 내 RSA 키, 15분 액세스 토큰. 갱신 토큰 없음 |
| 무효화 | JWT ID 폐기 목록 및 계정 credentialVersion 대조. 세션도 버전 대조 |
| OAuth 소셜 로그인 | Campus에는 미구현. Postman 도구 계정의 Google 로그인과 혼동하지 않음 |
| 복구 메일 | Jakarta Mail + Gmail SMTP STARTTLS 설정. 현재 535 / 5.7.8 인증 거부, 미해결 |

JWT는 토큰 형식, 쿠키는 저장·전송 수단이다. JWT도 쿠키에 담을 수 있지만 Campus JWT API는 Authorization 헤더를 사용한다. JPA는 규약, Hibernate는 ORM 구현체, H2는 DBMS이다.

## 실제 배포 라이브러리

| 라이브러리 | 버전 | 역할 |
|---|---|---|
| h2 | 2.3.232 | 파일 DBMS |
| jmustache | 1.16 | 서버 HTML 템플릿 |
| hibernate-core | 6.6.53.Final | Entity·ORM·트랜잭션 DB 연동 |
| spring-data-jpa | 3.5.13 | JpaRepository 구현 제공 |
| spring-security-core | 6.5.11 | 폼·세션·인증 기반 |
| jakarta.mail | 2.0.5 | SMTP 메일 전송 |
| jackson-databind | 2.21.4 | JSON 처리 |
| tomcat-embed-core | 10.1.55 | 내장 Servlet 서버 |
| nimbus-jose-jwt | 9.37.4 | RS256 JWT 발급·검증 |

주요 코드: [build.gradle](../../build.gradle), [SecurityConfig](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java), [JwtApiSecurityConfig](../../src/main/java/kr/ac/unilife/config/JwtApiSecurityConfig.java), [JwtLoginService](../../src/main/java/kr/ac/unilife/service/JwtLoginService.java), [RecoveryMailer](../../src/main/java/kr/ac/unilife/service/RecoveryMailer.java).

최승주: “도구와 라이브러리, 인증 방식을 구분하겠습니다. Gradle로 빌드하고 Spring Security로 세션과 JWT 인증을 구성했습니다. Nimbus가 서명 토큰을 처리하고, JPA·Hibernate가 H2와 연결합니다. 메일 라이브러리가 존재해도 SMTP 인증에 실패하면 실제 메일은 발송되지 않습니다.”

서태웅: “Postman은 시연·검증 도구이며 Campus의 프론트엔드 라이브러리가 아닙니다. 화면은 Mustache와 JavaScript를 사용합니다. 도구 계정 로그인과 Campus 사용자 로그인도 별개입니다.”
