# 사이트 코드 보기

사용자 요청에 따라 ‘함께 쓰는 도구’ 아래 로그인 사용자용 읽기 전용 소스 보기를 추가한다. 기존 Campus Glass 패널과 테마를 재사용하며 편집·실행·임의 파일 다운로드 기능은 만들지 않는다.

빌드할 때 현재 배포 소스만 묶고 실행 중 운영 파일 시스템은 탐색하지 않는다. 범위는 Java, Mustache, CSS/JS(무료 vendor와 라이선스 포함), application properties, 공개 대학 CSV, Gradle 설정, 프로젝트 실행 스크립트, Java/JS/Python 테스트 코드다. DB·.runtime·.env·로그·output·다운로드 fixture·이미지 바이너리·Git·의존성 캐시는 포함하지 않는다. API 키의 변수명/설정 예시는 읽을 수 있지만 실제 비밀값은 제공하지 않는다.

허용 경로만 빌드 snapshot에 넣고 symlink는 거부한다. archive는 static 밖의 classpath 전용이다. 서버는 정확한 파일 목록 조회만 제공하므로 path traversal이나 사용자 URL/파일 읽기가 없다. 기본 비밀값 형태를 가리고 Mustache 기본 escaping으로 코드의 script/HTML을 글자로 표시한다. 배포 전 실제 운영 비밀값이 snapshot에 없는지도 값 출력 없이 대조한다.

구현 순서: 비공개 경로/인증/마스킹/HTML 표시 회귀를 먼저 작성, snapshot 생성과 읽기 서비스, 화면/메뉴, 로컬 브라우저·빌드·실제 키 비노출 검사, 공개 반영 및 새로고침 재검증. 이번 변경은 사이트 코드 공개를 명시적으로 요청한 범위의 로그인 사용자 화면에 적용한다.

## 완료 및 검증 — 2026-11-10 KST

- 공개 https://campus.setda1494.dev/source 에 ‘함께 쓰는 도구 → 사이트 코드’ 연결 완료. 일반 로그인 사용자만 접근한다.
- 현재 배포 snapshot203개 파일을 이름/경로로 검색하고 읽을 수 있다. 줄바꿈 전환, 원문 HTML/script의 글자 표시, 양테마/PC·모바일 확인. 운영 파일은 탐색하지 않으며 수정/실행 기능은 없다. 코드 변경은 새 빌드·배포 후 갱신된다.
- Java140개 실패/오류/skip0, preview 전용 test/bootJar 성공. 인증·목록 외 경로·환경변수 기본값/접미사 비밀값·HTML escaping 회귀 포함. 독립 읽기 전용 검토 후 기본값 가림 예외를 보완했다.
- 실제 KASI 키·인코딩 변형, SMTP 비밀번호, Tunnel 토큰, 검증 계정 비밀번호가 raw snapshot에 없음을 값 출력 없이 대조했다. 이름/placeholder는 보이며 실제 운영값은 포함하지 않는다. 일반적인 비밀 리터럴 가림은 추가 방어이며 임의의 난독화된 비밀까지 판별하는 범용 보증은 아니다. 실제 키는 계속 .runtime 또는 환경변수로 관리한다.
- 로컬4조합과 실제 공개 로그인4조합에서 가로 넘침 없음/검색/줄바꿈 확인. Calendar Mustache를 읽어도 FullCalendar script는 실행되지 않음 확인. 실제 인증 요청으로 .runtime/kasi-key, .runtime/mail.json, .env, 경로 이탈 요청 모두404 확인. 비로그인 /source와 archive 경로는 로그인으로 이동한다.
- 자동 a11y 위반0, 배경 이미지 명암 등 incomplete2개와 실기기/스크린리더 검수는 별도다. 정상 콘솔/페이지 오류0.
- 공개 반영 전 이전 release/정상 종료 운영 DB0600백업, 동일 운영 DB·public/SMTP/Tunnel/KASI 설정 유지. 실제 특일정보 초기 캐시103/137 재확인. 새 release SHA25680384e0512d8736413b20ba7f648ea3f704f1c192a2e08c10a8f13bbb8908216.
- 원래 요청한 공개 새로고침 검증도 완료했다. 반영 전24회 및 새 버전 반영 후24회 모두 로그인 풀림0, 세션 쿠키 동일. 반영 후에는 매번 performance.timeOrigin이 증가하고 document.readyState=complete가 된 뒤 판정해 이전 문서 검사/중단된 탐색을 새로고침으로 세지 않았다. 소스10회·달력10회·기타4회이며 테스트 브라우저를 종료했다.

증거: output/source-viewer/의 privacy-check.json, public-verification.json, post-deploy-reloads.json, local-a11y.json, 공개/로컬 PNG와 RED/GREEN 로그. 배포 증거·백업은 output/deployments/latest-path.txt 및 해당 source-viewer 폴더. 기존 사용자 데이터/인증·배치/메일 설정을 변경하지 않았다. Git commit/push·회사 프로젝트·유료 API·시스템 설정 변경 없음.
