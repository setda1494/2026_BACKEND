# campus.setda1494.dev — Cloudflare Tunnel 연결

대상은 대학생활 플랫폼 하나이며 `setda1494.dev` 루트/다른 서브도메인/기존 SETDA 서비스는 변경하지 않는다.
Spring Boot는 Mac의 127.0.0.1:8080에서 실행하고 Cloudflare Tunnel이 외부 HTTPS 요청을 전달한다.
공유기 포트 포워딩이나 Mac의 8080 공개 바인딩은 사용하지 않는다.

## 사용자가 Cloudflare에서 등록할 값

Cloudflare One / Zero Trust에서 **Networks → Connectors → Cloudflare Tunnels**로 이동한다.
UI 이름이 바뀐 경우 아래 공식 가이드의 Dashboard 경로를 따른다.

1. cloudflared Tunnel을 만들고 이름을 `university-life-platform`으로 정한다.
2. Mac용 커넥터 설치 화면의 **터널 토큰 값**을 준비한다. 토큰/명령을 채팅에 보내지 않는다.
3. 이 Mac에는 프로젝트 전용 cloudflared 2026.10.7이 `.tools/cloudflared-2026.10.7/`에 준비되어 있다.
   시스템 서비스 설치 명령은 실행하지 않고 터미널에서 다음을 실행해 토큰을 저장한다.

```sh
cd /Users/a1/Projects/university-life-platform
python3 scripts/configure-access.py --tunnel
```

토큰은 `.runtime/cloudflare-token`에 0600으로 저장한다. 이 명령만으로 터널을 연결하지는 않는다.

4. Tunnel의 **Published application route / Public hostname**에 다음을 추가한다.

| 항목 | 값 |
|---|---|
| Subdomain | `campus` |
| Domain | `setda1494.dev` |
| Path | 비워 둠 |
| Service Type | `HTTP` |
| Service URL | `127.0.0.1:8080` |

대시보드에서 공개 호스트명을 저장하면 해당 Tunnel의 DNS 경로를 설정한다.
수동 DNS를 요구하는 경우 CNAME 이름은 `campus`, 대상은 생성된 Tunnel의 `<UUID>.cfargotunnel.com`이다.
UUID를 임의로 입력하거나 루트 레코드를 덮어쓰지 않는다. campus 레코드가 이미 있다면 먼저 용도를 확인한다.

## 서버와 터널 실행

Gmail 설정은 [ACCOUNT_RECOVERY_SETUP.md](ACCOUNT_RECOVERY_SETUP.md)를 먼저 완료한다.
공개 호스트명과 토큰이 준비된 후 터미널 두 개에서 실행한다.

터미널 A — 앱과 SMTP 설정 적용:

```sh
cd /Users/a1/Projects/university-life-platform
python3 scripts/run-configured.py --public --restart
```

터미널 B — 이 프로젝트 터널만 연결:

```sh
cd /Users/a1/Projects/university-life-platform
python3 scripts/run-tunnel.py
```

브라우저/외부 기기에서 **https://campus.setda1494.dev** 로 접속한다.
이 과정은 외부 발행이므로 준비한 앱/터널을 실행한 시점부터 접속이 가능해진다.
현재 구현 세션에서는 토큰을 입력받거나 DNS/터널을 생성하지 않았으므로 외부 접속은 아직 완료되지 않았다.

## 적용되는 공개 설정

- `public` 프로필: HTTPS base URL, Secure 쿠키, 루프백 바인딩 유지.
- 로컬 cloudflared에서 오는 CF-Connecting-IP/X-Forwarded-Proto만 Tomcat이 신뢰한다.
- 계정 복구 링크는 설정된 공개 URL로 생성하고 사용자 Host 헤더를 사용하지 않는다.
- 회복·로그인·개인 화면은 캐시하지 않는다. Cloudflare에서 이 사이트에 Cache Everything 규칙을 만들지 않는다.
- SSE 채팅은 no-store/no-transform 스트림과 재연결을 사용한다. 외부 경로에서도 실제 2인 채팅을 확인한다.
- H2와 메일/Tunnel 비밀정보를 웹으로 제공하지 않는다. 다른 origin 포트나 AI API를 Tunnel에 등록하지 않는다.
- 앱과 Mac이 켜져 있어야 접속된다. 재부팅 자동 실행은 아직 설정하지 않았다.

## 연결 후 확인

1. 외부 기기에서 회원가입/로그인 후 시간표/할 일 저장.
2. 실제 Gmail로 재설정 메일 요청, 링크의 도메인/만료/새 비밀번호 로그인 확인.
3. 독립 브라우저 두 개로 팀 채팅 송수신과 로그아웃/탈퇴 차단 확인.
4. DevTools에서 쿠키 Secure, HTTPS, 캐시 비활성화 확인.
5. 앱 DB는 정기 백업한다. 본 앱은 여전히 단일 Mac/H2 MVP이며 운영용 다중 인스턴스/DB 이전 검증은 별도다.

[Cloudflare Tunnel 대시보드 생성 공식 가이드](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/get-started/create-remote-tunnel/)
[Cloudflare Tunnel DNS 공식 가이드](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/routing-to-tunnel/dns/)

로컬 커넥터 출처: cloudflare/cloudflared GitHub release 2026.10.7, darwin-arm64.
배포 아카이브 SHA-256: `3586ccf397e98e5f437e60e7c307ca6ac463e110580503af8bb8e6f9ebf831bd`.
계정 인증/자동 업데이트/시스템 서비스 설치를 하지 않았으며 토큰 파일만 명시적으로 전달하여 실행한다.
