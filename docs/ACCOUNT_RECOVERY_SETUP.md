# 무료 계정 복구 사용과 Gmail 설정

## 지금 바로 사용: 복구 코드

1. http://localhost:8080 에서 로그인한다.
2. **내 프로필 → 계정 복구 설정**에서 현재 비밀번호를 입력한다.
3. 한 번 표시되는 복구 코드를 비밀번호 관리자 등 안전한 곳에 보관한다.
4. 로그인 화면의 **이메일 찾기** 또는 **비밀번호 찾기 → 복구 코드로 재설정**에서 사용한다.

이메일 확인은 코드를 소모하지 않는다. 비밀번호 재설정/코드 재발급 시 이전 코드는 무효화된다.
이메일 찾기에는 본인 확인 수단이 필요하므로 이름만으로 계정을 공개하지 않는다.
기존 계정도 로그인하여 복구 코드를 미리 발급해야 한다. 코드를 준비하지 않았고 이메일도 기억나지 않는
기존 계정은 이 기능만으로 찾을 수 없다. 복구 코드는 비밀번호와 같은 비밀정보이므로 공유하지 않는다.

## Gmail SMTP: 사용자가 설정할 것

개인 Gmail의 SMTP를 사용하며 별도 유료 메일 발송 API는 필요하지 않다. Gmail의 계정별 발송 한도는 적용된다.

1. [Google 계정 보안](https://myaccount.google.com/security)에서 **2단계 인증**을 켠다.
2. [앱 비밀번호](https://myaccount.google.com/apppasswords)에서 이 프로젝트용 비밀번호를 발급한다.
   앱 이름은 `대학생활 플랫폼` 등으로 정한다. 일반 Google 로그인 비밀번호를 사용하지 않는다.
3. Mac 터미널에서 실행한다.

```sh
cd /Users/a1/Projects/university-life-platform
python3 scripts/configure-access.py --mail
```

발송 계정 이메일과 앱 비밀번호 16자리를 **이 Mac의 터미널에만** 입력한다. 비밀번호는 화면에 표시되지 않는다.
설정은 `.runtime/mail.json`에 0600, 폴더는 0700으로 저장되며 Git에서 제외한다.
코드나 채팅에 앱 비밀번호를 붙이지 않는다. 설정 스크립트는 메일을 발송하거나 서버를 재시작하지 않는다.

로컬에서 사용할 때 적용:

```sh
python3 scripts/run-configured.py --restart
```

이 명령은 기록된 PID가 이 프로젝트 JAR인지 확인한 뒤 해당 서버만 재시작한다. 실행은 터미널에 유지되며 Ctrl+C로 종료한다.
별도 자동 시작 서비스/시스템 환경변수를 등록하지 않는다. 첫 테스트는 **본인 계정 이메일**로 재설정 메일을 요청한다.
SMTP 설정이 없으면 화면에 미설정 안내를 표시하고 복구 코드 방식은 계속 사용할 수 있다.
SMTP 연결 실패 시 서버 로그에 비밀값 없이 실패 유형을 기록하며, 전달하지 못한 링크는 무효화한다.
요청 화면은 계정 존재 여부를 공개하지 않으므로 SMTP의 실제 배달 성공을 보장하는 메시지는 표시하지 않는다.

## 외부 주소에서 사용할 때

Cloudflare 설정이 끝난 후 [EXTERNAL_ACCESS.md](EXTERNAL_ACCESS.md)의 public 실행 명령을 사용한다.
메일의 링크는 `https://campus.setda1494.dev/account/reset#token=…`으로 생성된다.
로그인 쿠키는 HTTPS 전용이며, 로컬 HTTP 주소에서 public 모드로 로그인하려고 하면 쿠키가 전달되지 않는다.
외부 주소로 접속한다. public 모드 전에 외부 연결을 준비하지 않으면 도메인 접속은 실패한다.

## 사용자가 확인할 오류

- 앱 비밀번호 메뉴가 없다면 2단계 인증과 계정/관리자 정책을 확인한다. 일부 계정에서는 제공되지 않는다.
- Gmail 계정 비밀번호를 변경하면 기존 앱 비밀번호가 취소될 수 있다. 새 앱 비밀번호로 다시 설정한다.
- 메일이 안 오면 스팸함/이메일 주소/앱 비밀번호/계정 발송 한도를 확인한다.
- `.runtime/`는 프로젝트 소스 공유나 백업 ZIP에 넣지 않는다. 필요한 경우 별도의 안전한 비밀정보 보관 수단을 쓴다.

[Google 앱 비밀번호 공식 안내](https://support.google.com/mail/answer/185833?hl=ko)
[Google SMTP 공식 안내](https://developers.google.com/workspace/gmail/imap/imap-smtp)
[OWASP 계정 복구 권고](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html)
