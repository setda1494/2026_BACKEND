# Postman 네이티브 시연 검수 결과

2026년 12월 2일 KST, Postman Desktop **12.39.2**의 Local Collection Runner에서 운영 HTTPS 시연을 직접 실행했다.

- 실제 앱에서 원본 JSON 파일을 가져왔다. Local 모드에서 JSON이 v3 YAML로 전환되는 것을 확인했다.
- 처음 생성된 매니페스트가 존재하지 않는 클라우드 컬렉션 ID를 참조하여 Collection not found가 발생했다. 이를 로컬 리소스 경로로 수정한 뒤 정상적으로 컬렉션과 Runner가 열렸다.
- 배포용 `Postman_v3_Local/.postman/resources.yaml`에는 localResources만 포함한다. 클라우드 workspace.id·리소스 ID·사용자 전역 변수·실행 이력은 넣지 않았다.
- 비공개 검수 폴더에서만 기존 검증 계정을 사용했다. 공유 환경 값은 빈 문자열이다. Postman Cloud로 비밀 값을 Push하지 않았다.
- 실제 앱 결과: **15개 요청, 테스트 30개 통과, 실패 0, 오류 0, 건너뜀 0**.
- Runner 화면의 실행 시각: 2026-12-02 **11:51:47 KST**, 소요 시간 **6초 959ms**, 평균 응답 **413ms**. 화면의 호스트 시간 12월 1일 18:51:47 PST를 KST로 환산했다.

| 순서 | 실제 상태 |
|---|---|
| S01 로그인 화면·CSRF | 200 |
| S02 폼 세션 로그인 | 302 |
| S03 보호 프로필 | 200 |
| S04 세션 일정 JSON | 200 |
| S05 세션만으로 JWT 전용 API | 401 |
| S06 세션 로그아웃 | 302 |
| S07 세션 로그아웃 후 보호 화면 | 302 |
| J01 JWT 발급 | 200 |
| J02 JWT 계정 확인 | 200 |
| J03 JWT 일정 JSON | 200 |
| J04 JWT 누락 | 401 |
| J05 JWT 변조 | 401 |
| J06 JWT 로그아웃 | 204 |
| J07 폐기 JWT 재사용 | 401 |
| C01 시연 변수 정리 | 200 |

현재 검수는 Node 호환 실행기만의 검수가 아니라 **Postman 앱 자체 실행 결과**이다. 다만 다른 Postman 버전·Cloud 모드, 네트워크 장애나 재부팅, SMTP 실제 수신을 모두 검증한 것으로 확대하지 않는다.

## 현재 복구 메일 상태

Gmail SMTP에 메일 전송 없이 단일 LOGIN 인증만 시도한 결과 **535 / 5.7.8 인증 거부**를 확인했다. 현재 복구 메일 발송은 미해결이다. 발송 계정의 유효한 앱 비밀번호를 소유자가 직접 입력해야 다음 인증 확인과 서버 적용을 진행할 수 있다. 이를 해결 완료나 수신 성공으로 표시하지 않는다.

참고: [Postman 로컬 매니페스트](https://learning.postman.com/docs/use/native-git/setup), [Gmail SMTP 오류](https://support.google.com/mail/answer/3726730).
