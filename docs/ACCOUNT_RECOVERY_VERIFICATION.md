# 계정 복구 검증 — 2026-11-08

## 완료

- 복구 코드 발급/재발급, 코드로 이메일 확인, 코드 또는 메일 링크로 비밀번호 재설정.
- 로그인 상태와 현재 비밀번호 재확인, CSRF, 공통 비밀번호 정책/확인 입력.
- 코드/토큰 256비트 난수와 SHA-256 저장, 링크 10분 만료·일회용, 재발급/사용 후 폐기.
- IP/이메일 제한, 유한 SMTP 작업 큐, 발송 실패한 토큰 무효화, 동일한 계정 존재 확인 응답.
- 비밀번호 변경 시 credentialVersion 증가, 기존 로그인/채팅 무효화.
- 인증 스냅샷 AccountPrincipal로 로그인/비밀번호 재설정 경쟁 상태 차단.
- 고정 공개 URL/fragment 링크, no-store/no-referrer, public 프로필 Secure 쿠키·루프백 Tunnel 헤더 처리.
- Gmail/Tunnel 비밀정보 숨김 입력·0600 파일/0700 디렉터리·Git 제외·쉘 실행 없는 JSON 설정.

## 자동 테스트

최종 `./scripts/gradle.sh clean test bootJar` → BUILD SUCCESSFUL.
Java 테스트 총 **54개**, 실패/오류/생략 0.
기존 38 + AccountRecoveryTest 10 + RecoveryMailTest 4 + RecoveryRateLimiterTest 1 + PublicProfileTest 1.
Node 기존 채팅 회귀 3개 통과, Python 비밀 설정 스크립트 3개 통과.

AccountRecoveryTest: 현재 비밀번호/CSRF, 해시 저장, GET 재노출 방지, 이메일 증빙, 재발급,
재설정/코드 소모/기존 세션, 잘못된 새 비밀번호 때 코드 보존, SMTP 미설정, 동시 사용 단 1회,
이미 열린 SSE 종료, 인증/재설정 경쟁 상태.
RecoveryMailTest: 로컬 SMTP 프로토콜 서버를 사용한 실제 JavaMail 메시지 전송,
고정 HTTPS 주소·Host 주입 차단·토큰 해시·일회용·교체/만료·동일 확인 응답·발송 실패 정리.
PublicProfileTest: 실제 임베디드 Tomcat 요청에서 로컬 프록시의 CF-Connecting-IP/X-Forwarded-Proto,
Secure 쿠키, 다른 외부 클라이언트의 복구 제한 분리를 확인. 실제 Cloudflare 경로 증거는 아니다.
Python: 실제 임시 폴더에서 Gmail 설정/터널 토큰의 권한·원문 비출력과 symlink 쓰기 거부.

로그: `output/recovery/final-all.log`, `final-js.log`, `python-tests.log`.
독립 읽기 전용 리뷰가 인증 성공 직전 재설정 시 새 세션 버전을 부여하는 P1 경쟁 상태를 발견했다.
테스트에서 RED를 재현한 뒤 인증 스냅샷 버전을 사용하도록 수정, 전체 GREEN. 수정 라운드 1회.

## 실제 실행/브라우저

격리된 18371 서버와 `data/recovery-smoke`에서 `scripts/recovery-smoke.py` 전체 PASS.
실제 쿠키 세션으로 코드 발급 → 이메일 확인 → 비밀번호 재설정 → 이전 세션 거부 → 새 비밀번호 로그인.
로그: `output/recovery/http-smoke.log`. 외부 메일/유료 API를 호출하지 않았다.
Chrome 분리 세션: 가입/로그인/복구 설정/현재 비밀번호/43자 코드 발급을 확인했다.
비밀 코드 원문은 보고서/스크린샷에 저장하지 않고 길이만 확인했다.
모바일 390px에서 메일 미설정 안내·비활성 발송 버튼·코드 대체 경로와 가로 넘침 없음 확인.
스크린샷: `output/recovery/settings.png`, `forgot-mobile.png`.

## 실제 서버와 외부 설정 상태

기존 8080 서버를 정상 종료하고 프로젝트 H2를 `output/backups/unilife-before-recovery-20261108.mv.db`(0600)로 백업했다.
같은 DB에 새 JAR를 실행, 복구 화면 HTTP 200 확인. 8080은 실행 상태로 유지한다.
Java/H2 시작 시 credentialVersion과 AccountRecovery 스키마가 추가되었으며 DB 초기화는 하지 않았다.
검증용 18371 서버와 임시 브라우저는 종료했다. 시스템 자동 실행/상주 서비스는 등록하지 않았다.

SMTP 비밀정보는 아직 제공/입력되지 않아 실제 Gmail 발송·수신은 미검증이다.
Cloudflare 계정 로그인/DNS/Tunnel 생성·토큰 입력·실제 외부 HTTPS 접속도 미완료다.
Mac arm64용 cloudflared 2026.10.7은 프로젝트 .tools/에 체크섬 검증하여 준비했으며 아직 연결하지 않았다.
도메인: `campus.setda1494.dev`. 설정 순서는 ACCOUNT_RECOVERY_SETUP.md와 EXTERNAL_ACCESS.md를 참고한다.
기존 SETDA 프로젝트/DB/컨테이너/루트 도메인/다른 호스트는 변경하지 않았다.

## 한계

기존 계정은 로그인 중일 때 복구 코드를 미리 발급해야 한다. 코드가 없고 이메일도 기억하지 못하면
이름만으로 계정을 찾거나 비밀번호를 공개하지 않는다. Gmail/Google 계정 정책과 발송 한도가 적용된다.
한 Mac/프로세스 기준 속도 제한이며 재시작하면 제한 기록은 초기화된다.
다중 인스턴스/메일 큐 내구성/운영 부하/전체 브라우저 검수와 H2→MySQL 이전은 후속 범위다.
