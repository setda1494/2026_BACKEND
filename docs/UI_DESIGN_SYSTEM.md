# Campus Glass Minimal

2026-11-08 구현. Spring Boot + Mustache + CSS + Vanilla JavaScript를 유지한다.

## 디자인 원칙

미니멀한 정보 구조를 우선하고 헤더·사이드바·일부 요약 카드와 확인창에만 은은한 글래스를 적용한다.
목록·입력 폼·시간표는 높은 불투명도의 surface로 읽기 쉽게 구성한다. 외부 폰트·이미지·프레임워크·유료 서비스는 추가하지 않았다.
시스템 한국어 글꼴, 16px 카드 모서리, 얇은 테두리, 작은 그림자, 180ms 전환을 사용한다.

## 토큰

소유 파일: `src/main/resources/static/css/app.css`. 기존 클래스도 공통 토큰을 사용한다.

| 토큰 | 라이트 | 다크 |
| --- | --- | --- |
| `--background` | #F5F7FB | #0F172A |
| `--surface` | #FFFFFF | #1E293B |
| `--primary` | #6366F1 | #A5B4FC |
| `--primary-hover` | #4F46E5 | #C7D2FE |
| `--text-primary` | #1F2937 | #F1F5F9 |
| `--text-secondary` | #64748B | #94A3B8 |
| `--border` | #E5E9F0 | #334155 |
| `--muted` (본문 보조색) | #526175 | #A4B2C7 |
| `--primary-control` | #4F46E5 | #A5B4FC |
| `--primary-ink` | #FFFFFF | #172039 |
| `--link` | #4F46E5 | #B8C4FF |

라이트의 흰 글자/#6366F1 조합은 일반 본문 AA 4.5:1에 조금 못 미치므로 버튼에는 #4F46E5를 사용한다.
성공·경고·오류의 원색은 #10B981/#F59E0B/#EF4444로 유지하며, 작은 상태 글자는 별도의 진한 텍스트/옅은 배경 토큰을 사용한다.
카드 간격은 기본 22px, 카드 내부 26px, 컨트롤 모서리 10px, 기본 전환은 `--motion:180ms`다.

## 공통 컴포넌트

| 구성 요소 | 구현 |
| --- | --- |
| Sidebar / Header | `partials/header.mustache`, 6개 주요 메뉴 + 알림·추천 도구, 현재 메뉴 `aria-current` |
| GlassCard / DashboardCard | `.panel.glass-card`, `.dashboard-grid`, `.today-panel`, `.urgent-panel` |
| PrimaryButton / SecondaryButton | `.button.primary` / `.button`, 기존 button에도 같은 스타일 |
| FormInput | 공통 input/select/textarea/label, 명시적 포커스와 오류 안내 |
| StatusBadge / ProgressBar | `.badge` 및 상태 클래스, 기존 진행률 markup |
| EmptyState | `.empty` 및 실제 비어 있는 데이터 조건문 |
| ConfirmDialog | `partials/dialog.mustache`, `form[data-confirm]`, 취소/확인, 미지원 환경의 native confirm |
| ToastNotification | 저장 후 `role=status` + 닫기 버튼, 6.5초 후 종료 |
| ThemeToggle | `partials/theme-toggle.mustache`, 설정의 명시적 라이트·다크 버튼 |
| 공통 자산 | `partials/assets.mustache`, `icons.mustache`의 로컬 SVG sprite |

확인창은 확인 form의 submit에서 원래 form을 한 번만 전송한다. 비동기 close 이벤트의 발생 시점에 의존하지 않는다.
할 일 체크박스는 기존 수정 Controller를 사용하며 제목·메모·기한·우선순위·수업 연결을 함께 보존한다.
상태 필터는 현재 렌더링된 목록을 전체/미완료/완료로 좁힌다. 서버 검색·페이지네이션 기능은 추가하지 않았다.

## 페이지 구성

- 대시보드: 환영·오늘 수업·마감 확인·과제·개인 할 일·시험·학사 일정·팀 진행률 Bento. 실제 서버 데이터만 표시한다.
- 시간표: 월~금 5열, 과목 ID에 따른 5가지 파스텔 톤, 시간·강의실. 주말 수업은 펼침 영역과 전체 목록에 보존한다.
- 과제·시험·학사 일정: 기존 분류/기한 정렬/상태/등록·수정·삭제를 유지한다.
- 개인 할 일: 우선순위와 마감 상태, 체크박스 완료 전환, 즉시 필터.
- 팀: 기존 목록·가입·팀원·팀 작업·진행률·채팅을 공통 카드/폼으로 정돈한다. 드래그 칸반은 구현하지 않았다.
- 인증·복구: 중앙 카드, 기존 CSRF/오류/복구 입력과 연결 유지.
- 설정: 프로필 저장·테마 선택·계정 복구 설정 연결.
- 알림·AI 추천·등록/수정 폼·오류: 동일한 공통 토큰/레이아웃을 사용한다.

## 반응형

- 기본: 236px 고정 사이드바, 최대 콘텐츠 1320px, 12열 Bento.
- 1200px 이하: 사이드바 216px, 카드 간격/내부 여백 축소, 상세 영역 한 열.
- 1000px 이하: 카드 2열 중심, 팀 영역 전폭, 헤더 프로필 이름 생략(접근 가능한 이름 유지).
- 900px 이하: 사이드바를 접는 메뉴로 전환. 열린 동안 본문 inert, 포커스 제한, Escape/배경/닫기 지원.
- 650px 이하: Bento/팀/시간표 세로 배치, 페이지 여백 축소, 폼 액션 재배치.
- 높이 800px 이하의 데스크톱은 메뉴 간격을 줄이고 사이드바 자체를 스크롤할 수 있다.
- 버튼 높이 44px 이상, 체크박스는 클릭 가능한 label 영역으로 감싼다.

## 테마와 접근성

`theme.js`를 CSS 전에 동기 실행해 첫 방문은 light, 이후 `unilife-theme` localStorage 값을 적용한다.
잘못된 값은 light로 처리한다. 저장소 차단 시 현재 페이지 전환은 유지하고 다른 탭의 storage 이벤트도 반영한다.
두 모드의 HTML/레이아웃은 동일하다. `@supports` 밖의 불투명 배경이 blur 미지원 대체값이다.
`prefers-reduced-motion:reduce`는 transition/animation을 끈다. 본문 바로가기, 레이블, focus-visible, 키보드 취소를 제공한다.
자동 검사 결과는 [UI_VERIFICATION.md](UI_VERIFICATION.md)를 참조한다. 실제 VoiceOver와 다른 브라우저 검증은 미완료다.

## 향후 개선 우선순위

1. 사용자 화면 검토 후 승인된 경우에만 공개 사이트 반영.
2. VoiceOver·Safari 및 실제 휴대폰에서 포커스/터치/긴 텍스트 검수.
3. 실사용 피드백에 따라 긴 목록 검색·페이지네이션과 학기 선택을 별도 기능으로 설계.


## 배경·글래스 복구 (2026-11-08 최신)

사용자가 제공한 `campus-glass-backgrounds.zip`의 두 WebP를 변형 없이
`static/images/backgrounds/campus-glass-light.webp`, `campus-glass-dark.webp`에 포함했다.
`--background-image`를 테마별로 바꾸고 body에 cover/center/no-repeat/fixed로 표시한다.
기본 background-color는 이미지 실패 시에도 유지한다. 이미지 위 보정층은 light 12%, dark 42%다.
패널 밖의 날짜/설명/푸터는 `--backdrop-text`(#475569 / #F1F5F9)로 명암을 보완한다.

| 영역 | 라이트 alpha | 다크 alpha |
| --- | --- | --- |
| 대시보드·팀 카드 (`--glass-bg`) | .52 | .60 |
| 일반 패널·인증·시간표 (`--glass-dense`) | .82 | .87 |
| 사이드바·헤더 | .68 | .76 |
| 확인창·토스트 (`--glass-modal`) | .95 | .96 |

지원 브라우저에서는 blur(18px) saturate(130%)와 WebKit 접두사를 사용한다.
전체 opacity를 낮추지 않는다. `@supports` 밖의 기존 surface가 미지원 fallback이다.
시간표는 부모 `.week-scroll`에 글래스를 적용하고 `.week-grid`는 투명하게 유지한다.
배경 이미지 두 URL만 비로그인 공개 자산으로 허용한다. 그 밖의 인증/CSRF/권한은 유지한다.
세부 원인·검증 한계는 [GLASS_BACKGROUND_VERIFICATION.md](GLASS_BACKGROUND_VERIFICATION.md)를 참조한다.
