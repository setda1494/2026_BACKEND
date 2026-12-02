# 알림·팀 채팅·로컬 AI 검증 — 2026-11-08

## 결과

`./scripts/gradle.sh clean test bootJar` → BUILD SUCCESSFUL.
Java/JUnit 총 38개, 실패·오류·생략 0. 기존 25개 + LateFeaturesTest 8개 + RecommendationBoundaryTest 5개.
`node --test src/test/js/chat.test.cjs` → 3개 통과, 실패 0.
ShellCheck(기존 셸 스크립트), JavaScript 구문 검사 3개, Python 스모크 스크립트 구문 검사 성공.
로그: `output/late/final-build.log`, `output/late/ui-green.log`.

## 테스트가 확인한 동작

- 개인 마감/현재 담당 작업만 알림, 완료/먼 일정 제외, 읽음 멱등·모두 읽음·타인 알림 차단.
- 메시지 저장, 현재 팀원만 조회/전송, 길이/빈 내용/CSRF 거부, 탈퇴 후 404, 팀 삭제 시 메시지 삭제.
- 커서 조회, 실제 로그인 세션의 SSE 시작 및 로그아웃 후 종료.
- 이미 완료된 emitter에 소속 해제 알림을 보내는 경쟁 상태가 전체 폴링을 중단시키지 않음.
- POST와 SSE 도착 순서가 뒤섞여도 ID 순서 유지, 재전송 중복 제거, bfcache 복귀 시 GET 재로드.
- AI 입력에는 본인 일정의 제한된 필드만 포함. 이름/이메일/메모 제외.
- AI가 잘못된 ID/JSON을 반환하거나 모델이 실패하면 오류 응답, 외부 제공자 전환 없음.
- 응답 스키마에 허용 ID enum, 추천 개수, 5~180분 범위를 명시.

## 독립 리뷰

별도 읽기 전용 리뷰가 채팅 순서 역전과 emitter 종료 경쟁 상태(P2 2건)를 발견했다.
Node와 Java 테스트에서 각각 RED를 확인한 후 수정해 GREEN. bfcache 복귀도 RED→GREEN.
리뷰 수정 라운드는 1회이며 author가 수정, 리뷰어는 파일/프로세스를 변경하지 않았다.
동시 추천 거부/90초 타임아웃/15개 입력 경계/50개 이상 재연결 배치의 모든 조합은 자동 테스트하지 않았다.
부하/운영 다중 인스턴스 환경, 브라우저 전 조합, 스크린리더 실기 검수는 범위 밖이다.

## 실제 HTTP·SSE·로컬 모델

격리된 `data/late-smoke` DB와 포트 18371에서 실행 JAR 검증.
`python3 -u scripts/late-feature-smoke.py --url http://127.0.0.1:18371 --ai` → 전체 PASS.
로그: `output/late/http-smoke-updated.log`.
독립 쿠키 세션 2개: 저장/실시간 SSE 전달 → 팀원 제거 → 기존 스트림 access-revoked → 후속 조회 404.
기한 알림 → 모두 읽음 → feed의 미확인 0 확인.
실제 설치된 Ollama qwen3:8b가 개인 할 일을 기반으로 JSON 추천을 생성해 서버 화면에 렌더링했다.
단위/통합 AI 경계 테스트의 로컬 HTTP 스텁은 모델 품질 증거가 아니며, 위 실제 생성과 구분한다.

초기 실제 생성 1회는 출력 검증에서 502로 거부되었다. 출력 원문을 사용자 데이터 로그로 저장하지 않았다.
정확한 최초 위반 필드는 확정하지 않았으며, 프롬프트/스키마에 ID·중복·추천 개수·시간 제약을 강화한 후
독립 HTTP와 브라우저에서 각각 실제 생성에 성공했다. 모델이 매번 유효한 결과를 내는 것은 보장하지 않는다.
잘못된 결과를 거부하고 일정을 보존하는 것이 의도한 동작이다.

## 실제 Chrome

기존 로그인/프로필과 분리된 임시 세션 2개에서 신규 가상 사용자 가입·로그인·팀 참가.
팀장→팀원 메시지, 팀원→팀장 답장을 화면 새로고침 없이 확인.
390px 모바일: 본문 scrollWidth=390, 실시간 연결됨·메시지 2개 확인.
마감 일정 추가 후 알림 1개와 알림 목록 확인. 추천 버튼을 눌러 실제 qwen3:8b 생성 결과·관련 일정 링크 확인.
스크린샷은 `output/late/chat-desktop.png`, `chat-mobile.png`, `notifications.png`, `recommendations.png`.
스크린샷을 열어 확인했다. 날짜 입력은 CLI datetime fill 제한 때문에 DOM value/change를 사용했다.

## 실제 서비스 반영

기존 프로젝트 8080 서버를 정상 종료한 상태에서 `data/unilife.mv.db`를
`output/backups/unilife-before-late-features-20261108.mv.db`로 복사(0600)했다.
동일 일반 프로필·기존 DB로 새 JAR를 실행했으며 로그인과 채팅 JS HTTP 200을 확인했다.
8080 서버를 실행 상태로 유지한다. PID는 `output/local-server.pid`, 로그는 `output/local-server.log`.
18371 검증 서버와 두 임시 브라우저만 종료했다. 재시작 전 세션은 종료되어 재로그인이 필요하다.
Ollama 서비스 설정·모델 설치/다운로드·SETDA·다른 프로젝트·외부 계정·원격 저장소는 변경하지 않았다.

## 계정 복구 질문

구글·카카오 같은 타사 웹사이트 로그인 연결은 선택 사항이다. 일반 비밀번호 재설정은
등록된 이메일로 짧은 유효기간의 일회용 링크를 전달하는 방식이며 SMTP 등 메일 전달 수단이 필요하다.
기존 비밀번호를 복호화하거나 보여주는 기능은 만들지 않는다.
이메일 찾기는 미리 검증된 휴대폰·복구 이메일·복구 코드 같은 별도 확인 수단이 필요하다.
현재 모델의 이름·이메일·암호 해시만으로 계정을 공개하지 않는다. 계정 복구와 실제 발송 연결은 미구현이다.
참고: https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html
