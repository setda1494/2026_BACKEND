# 배경 적용·글래스 복구 검증

2026-11-08. 대상은 university-life-platform의 로컬 미리보기다. 공개 배포/커밋/push 없음.

## 원인과 변경

수정 전 Chrome computed style(`output/glass-backgrounds/before-render.json`):

- body background-image는 none. 프로젝트에 요청된 배경 WebP가 없었다.
- 대시보드 7개 카드 중 6개는 rgb(255,255,255), backdrop-filter:none.
- 사이드바 alpha .86 / 헤더·오늘 수업 .83, 단색 배경이라 반투명/블러가 육안으로 거의 드러나지 않았다.
- app-shell/workspace/main은 투명, opacity:1, z-index:auto로 부모 차폐·stacking 오류가 아니었다.
- Chrome은 backdrop-filter 지원. CSS HTTP 200과 no-cache/no-store 헤더가 확인돼 캐시/로딩 실패는 재현되지 않았다.

수정 파일:

1. `src/main/resources/static/css/app.css`: 테마별 배경·보정층, 반투명 영역 토큰, blur(18px) saturate(130%) 및 WebKit 접두사.
2. `static/images/backgrounds/campus-glass-light.webp`, `campus-glass-dark.webp`: 제공 ZIP에서 원본 그대로 추가(16,700 / 21,222 bytes).
3. `SecurityConfig.java`: 로그인 전 이미지 요청 302를 실패 HTTP 테스트로 재현한 뒤 두 파일 URL만 permitAll. 다른 이미지/보호 화면 인증 유지.
4. `UiPresentationTest.java`: WebP HTTP 200·MIME·파일 signature, 보호 경로 로그인 리다이렉트 회귀 테스트 1개 추가.
5. UI 디자인 문서·PROGRESS·HANDOFF 갱신.

템플릿·Controller·서비스·DB 스키마는 이번 변경에서 수정하지 않았다.
반투명 처리는 배경색 alpha만 사용하며 패널/텍스트 전체 opacity는 1이다.
대시보드/팀 카드는 alpha .52/.60, 일반 목록·폼·인증·시간표는 .82/.87, 헤더·사이드바 .68/.76, 모달 .95/.96이다.
시간표는 불투명하던 부모 week-scroll에 직접 글래스를 적용하고 자식 week-grid는 투명하게 둔다.
blur 미지원은 원래 불투명 surface로 돌아가며 이미지 실패 시 body 기본 테마색이 남는다.

## 실제 브라우저 검증

별도 ephemeral agent-browser Chrome 세션, localhost:18371, 분리된 demo H2. 실제 사용자 데이터/SMTP는 사용하지 않았다.

| 화면 | PC 1440×900 | 모바일 390×844 |
| --- | --- | --- |
| 대시보드 | Light/Dark 통과 | Light/Dark 통과 |
| 시간표 | Light/Dark 통과 | Light/Dark 통과 |
| 과제 / 시험 (각각 검사) | Light/Dark 통과 | Light/Dark 통과 |
| 개인 할 일 | Light/Dark 통과 | Light/Dark 통과 |
| 팀 목록 / 팀 상세 (각각 검사) | Light/Dark 통과 | Light/Dark 통과 |
| 설정 | Light/Dark 통과 | Light/Dark 통과 |
| 로그인 / 가입 (각각 검사) | Light/Dark 통과 | Light/Dark 통과 |

총 10페이지 × 2테마 × 2크기 = 40조합.
각 조합에서 실제 background URL·이미지 decode·cover, 모든 패널 rgba/filter/opacity:1, 가로 넘침 없음을 확인했다.
대시보드 4조합·시간표·팀 상세·인증의 스크린샷을 저장하고 대표 화면을 직접 검토했다.
카드 아래 이미지의 색/형태가 은은하게 비치고 블러 처리되는 모습, 글자·버튼의 선명함을 확인했다.

실제 기능: demo 로그인 → 개인 할 일 등록 → 완료 체크 → 메모 수정/저장 → 확인창 삭제 → 재조회에서 삭제 확인.
HTML datetime-local은 CLI fill이 값을 넣지 못해 브라우저 native value/input/change로 날짜만 입력했다. 나머지는 실제 클릭·폼 전송을 사용했다.
테마 dark 선택 후 reload에도 dark 유지. 모바일 메뉴의 본문 inert·포커스 진입·Escape 복귀 확인.
확인창 모바일 screenshot과 기능 결과는 functional-check/menu-open/menu-closed JSON에 기록했다.
CSS @supports 규칙을 런타임에서 제외하는 시뮬레이션에서 light/dark 패널이 각각 rgb(255,255,255)/rgb(30,41,59), filter:none으로 돌아감을 확인하고 reload로 복원했다.
브라우저 errors/console 목록은 비어 있고 서버 log에 ERROR/WARN 없음.

## 접근성 결과와 한계

axe: 40조합 위반 0건. 다만 모든 조합의 color-contrast 규칙은 이미지 배경 때문에 incomplete 1개였다.
따라서 자동 AA 전체 통과로 주장하지 않는다.
별도 원본 이미지 전체 픽셀/배경 보정층/카드 alpha/saturate 합성 근사 계산에서 최소 대비:

| 텍스트 | Light | Dark |
| --- | --- | --- |
| 패널 밖 주요 글자 | 9.414:1 | 4.690:1 |
| 패널 밖 설명/푸터 | 4.860:1 | 4.690:1 |
| 카드 보조 글자 | 5.133:1 | 4.953:1 |

보정 전에는 이미지 밝은 부분의 보조 글자가 4.5:1 미만으로 계산돼 wash(light .12/dark .42)와 전용 글자색을 추가했다.
위 수치는 브라우저의 최종 화면 픽셀/OS 색 관리까지 측정한 인증값이 아니다. blur 주변 혼합/모든 개별 상태의 대비를 전부 보장하지 않는다.
실제 VoiceOver·Safari·Firefox·실제 휴대폰 검수는 미완료다.

## 빌드·회귀와 증거

- Gradle test bootJar 성공: Java 58, 실패/오류/생략 0.
- Node 12 / Python 4 통과.
- 공개 기존 CSS 바이트 유지와 공개 로그인 HTTP 200을 별도 확인. 공개 UI 반영은 하지 않았다.
- 빌드: 기존 `output/ui-glass/preview.init.gradle`을 지정해 전용 preview jar만 생성.
- localhost:18371은 사용자의 검토를 위해 유지하며 브라우저 QA 세션만 종료한다.
- 사전 소스 백업: output/glass-backgrounds/before-backgrounds.tar.gz. 비밀값/운영 DB는 포함하지 않았다.
- 증거: output/glass-backgrounds/build.log, assets-red.log, js.log, python.log, page-report.json,
  render-*.json, axe-*.json, contrast-before-wash.json, contrast-final.json, fallback-simulation.json,
  browser-errors.json, browser-console.json, server.log 및 *.png.

## 다음 우선순위

1. 사용자 화면 검토/명시적 배포 승인 후 공개 반영과 공개 회귀 확인.
2. Safari·실제 휴대폰·VoiceOver 검수, 배경/blur 렌더링과 동작 성능 확인.
3. 별도 기능 범위에서 긴 목록 검색/페이지네이션·학기 선택 UX 진행.


## 승인 후 공개 배포 (최신)

사용자의 명시적 승인으로 검증된 UI JAR를 운영 public 프로필에 반영했다.
운영 DB 종료 상태 백업과 이전 release를 보관하고 기존 SMTP/Tunnel 설정을 유지했다.
공개 /login·CSS·두 WebP HTTP 200 및 소스 일치, 실제 도메인 light desktop/dark mobile 렌더링,
테마 reload 유지, 브라우저 오류 0 확인. 이번에는 실제 사용자 계정 로그인/메일 발송을 재실행하지 않았다.
증거: output/deployments/latest-path.txt가 가리키는 deployment.json 및 public-*.json/png.
이 문서 앞부분의 “배포 승인 대기”는 배포 이전 검증 이력이다.
