> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 핵심 소스코드 해설과 전수 색인

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## 먼저 알아둘 기초 개념

HTTP 요청은 브라우저가 보내는 메서드·경로·필드이며 Controller는 이를 Java 입력으로 바꾼다. Service는 누가 어떤 데이터를 바꿀 수 있는지와 업무 규칙을 검사한다. Repository는 Entity를 읽고 저장한다. Mustache는 서버가 Model 값을 HTML로 치환하는 View다. record 입력 DTO와 JPA Entity는 책임이 다르다.

아래 함수명과 코드 줄 번호는 분석 당시 로컬 소스 기준이며 배포 번들과 일치한다. 일부 메서드가 긴 한 줄로 작성되어 줄 번호가 같아도 여러 문장이 들어 있다. 번호가 붙은 코드 블록은 원문 일부이며 파일 전체를 대체하지 않는다.

## 기능 찾아보기

- F01 회원가입과 비밀번호 저장
- F02 세션 로그인과 로그아웃
- F03 프로필과 소속 대학 변경
- F04 대학 검색과 카탈로그 관리
- F05 수업 시간표 CRUD와 시간 충돌 검사
- F06 과제 시험 할 일 개인 일정 CRUD
- F07 팀 생성 참가와 구성원 권한
- F08 팀 작업 칸반 상태 댓글과 활동 이력
- F09 팀 채팅 JSON 전송과 SSE 수신
- F10 통합 대시보드
- F11 통합 캘린더와 JSON 이벤트 피드
- F12 공식 학사일정 동기화와 변경 이력
- F13 특일정보 연간 캐시
- F14 학습계획 CRUD와 공강 기반 자동 분할
- F15 팀 공통 공강
- F16 알림 파생과 읽음 상태
- F17 화면 위젯과 알림 개인화
- F18 계정 복구 코드와 메일 링크
- F19 학교 지역 날씨 조회
- F20 로컬 AI 학습 추천
- F21 운영 상태와 배포 소스 열람

## F01 회원가입과 비밀번호 저장

### 목적

이메일 계정을 생성하고 사용자가 선택한 대학을 연결한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [AuthController.java 20행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L20) | 입력 DTO 검증 후 AccountService.register 호출 |
| [Forms.java 11행](../../src/main/java/kr/ac/unilife/web/Forms.java#L11) | 이메일·이름 정규화 및 길이·형식 검증 |
| [AccountService.java 20행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L20) | 중복 이메일 검사, 대학 선택, BCrypt 해시, saveAndFlush |
| [AccountService.java 32행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L32) | 10자 이상·UTF-8 72바이트 이하 검사 |

### 핵심 원문

[AccountService.java 20행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L20) · 원본 20–27행

```java
  20 |     public void register(Forms.Register form) {
  21 |         if(users.existsByEmail(form.email())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"이미 가입한 이메일입니다.");
  22 |         validatePassword(form.password());
  23 |         University university=universities.selection(form.universityId());
  24 |         AppUser user=new AppUser(); user.setEmail(form.email()); user.setName(form.name()); user.setPasswordHash(encoder.encode(form.password()));
  25 |         user.setUniversity(university);
  26 |         users.saveAndFlush(user);
  27 |     }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

Forms.Register 생성 → 공백 제거·이메일 소문자화 → @Valid → 중복 검사 → 비밀번호 바이트 제한 → 대학 ID 검증 → encoder.encode → saveAndFlush → 로그인 화면 이동.

- 요청: POST /register; 폼 email, password, name, universityId 및 CSRF. 일반 가입 시 실제 비밀번호 예제는 기록하지 않는다.
- 응답: 성공 302 /login?registered. 잘못된 형식·중복은 400 오류 화면.
- DB 연결: APP_USER, UNIVERSITY

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** DTO와 Service 검증을 나누면 HTTP 입력 형식과 업무 규칙을 별도로 설명할 수 있다. 해시를 저장하여 원문 비밀번호를 보관하지 않는다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 애플리케이션 중복 검사와 DB EMAIL UNIQUE를 함께 사용한다.
- 한계: 이메일 소유 확인을 통한 가입은 없다. UNIQUE 충돌을 처리하지만 비밀번호나 복구 수단의 실제 사용자 보관까지 보장하지 않는다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF010["회원가입 폼"] --> NF011
 NF011["AuthController"] --> NF012
 NF012["AccountService"] --> NF013
 NF013["UserRepository"] --> NF014
 NF014["APP_USER"]
```

### 교수님께 설명하는 말

> 회원가입 요청은 먼저 DTO에서 검증합니다. 그다음 서비스에서 이메일 중복과 대학 ID를 확인하고, 비밀번호를 BCrypt로 해시해서 저장합니다. BCrypt는 나중에 원문으로 복호화하는 방식이 아니라 입력 비밀번호와 저장 해시를 비교하는 방식입니다.

## F02 세션 로그인과 로그아웃

### 목적

로그인한 사용자와 다음 요청의 인증 상태를 연결한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [SecurityConfig.java 23행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L23) | 공개 경로와 인증 경로, formLogin 및 logout 설정 |
| [SecurityConfig.java 18행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L18) | 이메일 정규화 및 UserRepository 조회 |
| [AccountPrincipal.java 11행](../../src/main/java/kr/ac/unilife/config/AccountPrincipal.java#L11) | DB 계정을 Spring Security 사용자로 변환 |
| [CredentialVersionFilter.java 14행](../../src/main/java/kr/ac/unilife/config/CredentialVersionFilter.java#L14) | 비밀번호 변경에 따른 세션 버전 재확인 |
| [AccountService.java 36행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L36) | 세션 자격 버전과 DB 버전 비교 |

### 핵심 원문

[SecurityConfig.java 23행](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L23) · 원본 23–35행

```java
  23 |     @Bean SecurityFilterChain security(HttpSecurity http,kr.ac.unilife.service.AccountService accounts) throws Exception {
  24 |         return http.authorizeHttpRequests(a -> a.requestMatchers(org.springframework.http.HttpMethod.GET,"/api/universities","/favicon.ico").permitAll().requestMatchers(org.springframework.http.HttpMethod.HEAD,"/favicon.ico").permitAll().requestMatchers("/login", "/register", "/account/**", "/css/**", "/js/**", "/error",
  25 |                 "/images/backgrounds/campus-glass-light.webp", "/images/backgrounds/campus-glass-dark.webp").permitAll().anyRequest().authenticated())
  26 |             .formLogin(f -> f.loginPage("/login").successHandler((request,response,authentication) -> {
  27 |                 request.getSession().setAttribute("UNILIFE_CREDENTIAL_VERSION",((AccountPrincipal)authentication.getPrincipal()).getCredentialVersion()); response.sendRedirect("/");
  28 |             }).failureUrl("/login?error"))
  29 |             .addFilterBefore(new CalendarStyleNonceFilter(),org.springframework.security.web.header.HeaderWriterFilter.class)
  30 |             .addFilterAfter(new CredentialVersionFilter(accounts),org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
  31 |             .logout(l -> l.logoutSuccessUrl("/login?logout"))
  32 |             .headers(h -> h.referrerPolicy(r -> r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)).addHeaderWriter((request,response)->response.setHeader("Content-Security-Policy",CalendarStyleNonceFilter.policy(request))))
  33 |             .build();
  34 |     }
  35 | }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

CSRF·인증 필터 → 이메일로 UserDetails 로드 → 프레임워크 인증 처리에서 BCrypt 비교 → 성공 핸들러가 credential version을 세션에 기록 → 이후 CredentialVersionFilter가 버전 확인.

- 요청: GET /login은 화면. POST /login은 username 필드에 이메일, password, CSRF를 전송한다. POST /logout도 CSRF를 사용한다.
- 응답: 성공 302 /, 실패 302 /login?error, 로그아웃 후 302 /login?logout. 인증 후 요청은 서버 세션 쿠키로 연결한다.
- DB 연결: APP_USER. 로그인 자체는 별도 로그인 테이블에 저장하지 않는다.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** Spring Security의 표준 필터 흐름을 사용하면 별도 로그인 Controller에서 비밀번호 비교·세션 처리를 중복 구현하지 않아도 된다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: CSRF, 세션, 경로 권한과 BCrypt를 공통 보안 계층에 모은다.
- 한계: 기존 화면은 세션이며 OAuth 소셜 로그인은 없다. 로컬 JWT API 추가는 마지막 보완 절을 참고한다. 서버 메모리 세션이므로 재시작·다중 서버 세션 공유는 별도 과제다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF020["브라우저 폼"] --> NF021
 NF021["Spring Security 필터"] --> NF022
 NF022["UserDetailsService"] --> NF023
 NF023["UserRepository"] --> NF024
 NF024["APP_USER"]
```

### 교수님께 설명하는 말

> 로그인 화면은 Controller가 만들지만 POST 로그인 처리는 Spring Security 필터가 담당합니다. 사용자 조회는 UserDetailsService로 연결하고, 성공하면 세션에 사용자 인증 상태와 자격 버전을 둡니다. 따라서 JWT를 브라우저 저장소에 보관하는 구조는 아닙니다.

## F03 프로필과 소속 대학 변경

### 목적

표시 이름과 소속 대학을 수정하여 학교 일정·지역 날씨 기준을 바꾼다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [AuthController.java 24행](../../src/main/java/kr/ac/unilife/web/AuthController.java#L24) | 현재 Principal의 프로필 수정 |
| [AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42) | 선택 대학 검증 후 관리 상태 Entity 변경 |
| [UniversityCatalogService.java 43행](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L43) | 유효한 대학 ID 또는 미선택 null 처리 |

### 핵심 원문

[AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42) · 원본 42–45행

```java
  42 |     public void updateProfile(String email, Forms.Profile form) {
  43 |         University university=universities.selection(form.universityId());
  44 |         AppUser user=current(email); user.setName(form.name()); user.setUniversity(university);
  45 |     }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

인증 사용자 조회 → universityId 확인 → user.setName·setUniversity → 트랜잭션 종료 시 변경 반영.

- 요청: GET /profile, POST /profile; name, universityId, CSRF.
- 응답: GET 200 HTML, POST 302 /profile?saved.
- DB 연결: APP_USER, UNIVERSITY

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** JPA가 관리하는 Entity를 트랜잭션 안에서 수정하여 변경 감지를 활용한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 대학을 일정마다 반복 입력하지 않고 계정 관계로 공유한다.
- 한계: 학교 변경이 개인·팀 데이터를 삭제하지 않는다. 이메일 변경·회원 탈퇴는 해당 API에 없다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF030["설정 폼"] --> NF031
 NF031["AuthController"] --> NF032
 NF032["AccountService"] --> NF033
 NF033["UserRepository"] --> NF034
 NF034["APP_USER"]
```

### 교수님께 설명하는 말

> 프로필 수정에는 요청에서 사용자 ID를 받지 않고 로그인한 계정을 사용합니다. 기존 Entity의 이름과 대학을 바꾸면 트랜잭션이 끝날 때 JPA가 변경을 DB에 반영합니다. 대학을 바꿔도 개인 일정은 그대로입니다.

## F04 대학 검색과 카탈로그 관리

### 목적

학교·캠퍼스·지역·유형을 검색하고 계정에 연결할 유효한 선택지를 제공한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [UniversityCatalogController.java 11행](../../src/main/java/kr/ac/unilife/web/UniversityCatalogController.java#L11) | 공개 JSON 결과 record 변환 |
| [UniversityCatalogService.java 33행](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L33) | 필터 허용값, LIKE 이스케이프, 최대 30건 |
| [UniversityRepository.java 11행](../../src/main/java/kr/ac/unilife/domain/UniversityRepository.java#L11) | 바인딩 JPQL 검색 |
| [UniversityCatalogService.java 48행](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L48) | 시작 시 누락 행과 학교 유형 보완 |
| [university-selector.js 13행](../../src/main/resources/static/js/university-selector.js#L13) | 250ms 지연, 취소 및 응답 순서 검사 |

### 핵심 원문

[UniversityCatalogService.java 33행](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L33) · 원본 33–42행

```java
  33 |     public List<University> search(String query,String region,String schoolType) {
  34 |         region=region==null || region.isBlank()?null:region.strip();
  35 |         schoolType=schoolType==null || schoolType.isBlank()?null:schoolType.strip();
  36 |         if((region!=null && !REGIONS.contains(region)) || (schoolType!=null && !Set.of("UNIV","COLLEGE").contains(schoolType)))
  37 |             throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"지역 또는 학교 유형을 다시 선택해 주세요.");
  38 |         String term=query==null?"":query.strip().toLowerCase(Locale.ROOT);
  39 |         if(term.length()>100) return List.of();
  40 |         term=term.replace("!","!!").replace("%","!%").replace("_","!_");
  41 |         return universities.search("%"+term+"%",region,schoolType,PageRequest.of(0,30));
  42 |     }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

검색 입력 → 250ms 지연 → 이전 요청 취소 → GET → 지역·학교 유형 검사 → %와 _ 이스케이프 → Pageable 30건 → record JSON → 선택 목록 갱신.

- 요청: GET /api/universities?q=&region=&schoolType=. 공개 조회이며 학교 유형은 UNIV 또는 COLLEGE.
- 응답: 200 JSON 배열: id, name, campusName, region, calendarSupportStatus, schoolType. 최대 30건.
- DB 연결: UNIVERSITY

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 작은 공개 검색 API와 서버에서 검증한 ID 선택을 결합해 학교명을 자유 문자열로 저장하는 불일치를 줄인다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 캠퍼스·지역 식별과 검색 응답 순서 뒤바뀜을 함께 고려한다.
- 한계: 검색은 첫 30건이며 사용자 페이지 이동 API는 없다. 카탈로그 존재는 해당 학교 공식 일정의 연동 완료를 뜻하지 않는다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF040["학교 선택 JS"] --> NF041
 NF041["UniversityCatalogController"] --> NF042
 NF042["UniversityCatalogService"] --> NF043
 NF043["UniversityRepository"] --> NF044
 NF044["UNIVERSITY"]
```

### 교수님께 설명하는 말

> 학교 검색은 공개 API입니다. 대학 목록에 있다고 모두 학사일정이 자동 연동되는 것은 아니고, 별도의 지원 상태를 반환합니다. 검색어는 바인딩하고 LIKE 특수문자도 처리하며, 브라우저는 늦게 도착한 예전 검색 결과를 무시합니다.

## F05 수업 시간표 CRUD와 시간 충돌 검사

### 목적

사용자별 주간 수업 시간을 관리한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [PlannerController.java 34행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L34) | 수업 폼 등록 |
| [PlannerService.java 30행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L30) | 소유권·시작 종료·요일별 겹침 검증 |
| [PlannerService.java 38행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L38) | 일정의 수업 참조를 해제한 후 삭제 |
| [CourseRepository.java 5행](../../src/main/java/kr/ac/unilife/domain/CourseRepository.java#L5) | 사용자 소유 수업 조회 |

### 핵심 원문

[PlannerService.java 30행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L30) · 원본 30–41행

```java
  30 |     public void saveCourse(String email,Long id,Forms.CourseForm f) {
  31 |         AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow(); Course c=id==null?new Course():ownedCourse(id,user);
  32 |         if(!f.endsAt().isAfter(f.startsAt())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"종료 시간은 시작 시간보다 늦어야 합니다.");
  33 |         boolean conflict=courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(user.getId()).stream().anyMatch(other -> !Objects.equals(other.getId(),id)&&other.getDayOfWeek()==f.dayOfWeek()&&f.startsAt().isBefore(other.getEndsAt())&&f.endsAt().isAfter(other.getStartsAt()));
  34 |         conflict=conflict||study.findByOwnerIdOrderByStartsAtAsc(user.getId()).stream().anyMatch(s->!s.getStartsAt().toLocalDate().isBefore(LocalDate.now(clock))&&s.getStartsAt().getDayOfWeek().getValue()==f.dayOfWeek()&&f.startsAt().isBefore(s.getEndsAt().toLocalTime())&&f.endsAt().isAfter(s.getStartsAt().toLocalTime()));
  35 |         if(conflict) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"같은 요일의 수업 시간과 겹칩니다.");
  36 |         c.setOwner(user); c.setTitle(f.title().trim()); c.setDayOfWeek(f.dayOfWeek()); c.setStartsAt(f.startsAt()); c.setEndsAt(f.endsAt()); c.setLocation(f.location()==null?"":f.location().trim()); courses.save(c);
  37 |     }
  38 |     public void deleteCourse(String email,Long id) {
  39 |         Course c=ownedCourse(id,accounts.current(email)); items.findByCourseId(id).forEach(i -> i.setCourse(null)); courses.delete(c);
  40 |     }
  41 |     @Transactional(readOnly=true) public List<Map<String,Object>> items(String email,Kind kind) {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

Forms.CourseForm 검증 → 현재 사용자 → 기존 수업 소유권 → 종료가 시작 이후인지 검사 → 같은 요일 시간 겹침 검사 → 저장.

- 요청: GET /courses, /courses/new, /courses/{id}/edit; POST /courses 및 /courses/{id}. title, dayOfWeek, startsAt, endsAt, location.
- 응답: 조회 200 HTML, 등록·수정·삭제 302 /courses. 검증 실패 400, 다른 사용자 항목 404.
- DB 연결: COURSE, APP_USER; 삭제 시 WORK_ITEM.COURSE_ID 해제.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 주간 수업 한 행을 한 번의 요일·시간 구간으로 표현해 조회와 겹침 판단을 단순하게 한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 개인 시간표 격리와 서버 측 시간 검증이 있다.
- 한계: 같은 과목이 주 2회면 2행이다. 학기·휴강·보강·반복 예외 모델은 없다. 모든 시간 충돌의 동시 요청 직렬화까지 보장한 구조는 아니다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF050["시간표 폼"] --> NF051
 NF051["PlannerController"] --> NF052
 NF052["PlannerService"] --> NF053
 NF053["CourseRepository"] --> NF054
 NF054["COURSE"]
```

### 교수님께 설명하는 말

> 한 수업 행은 매주 한 번의 시간 구간입니다. 예를 들어 화요일과 목요일에 같은 과목이 있으면 두 행으로 등록합니다. 저장 전에는 같은 사용자의 같은 요일 수업과 시간이 겹치는지 확인합니다.

## F06 과제 시험 할 일 개인 일정 CRUD

### 목적

종류가 다른 개인 마감 항목을 공통 규칙으로 관리한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [PlannerController.java 62행](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L62) | 개인 일정 폼 처리 |
| [PlannerService.java 45행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L45) | 소유 수업 확인 후 저장 |
| [PlannerService.java 41행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L41) | 소유자별 목록과 종류 필터 |
| [PlannerService.java 50행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L50) | 학습 세션 연결을 해제한 뒤 삭제 |
| [ItemRepository.java 5행](../../src/main/java/kr/ac/unilife/domain/ItemRepository.java#L5) | id와 ownerId를 함께 조건으로 조회 |

### 핵심 원문

[PlannerService.java 45행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L45) · 원본 45–51행

```java
  45 |     public void saveItem(String email,Long id,Forms.ItemForm f) {
  46 |         AppUser user=accounts.current(email); WorkItem i=id==null?new WorkItem():ownedItem(id,user);
  47 |         Course course=f.courseId()==null?null:ownedCourse(f.courseId(),user);
  48 |         i.setOwner(user); i.setCourse(course); i.setTitle(f.title().trim()); i.setKind(f.kind()); i.setDueAt(f.dueAt()); i.setPriority(f.priority()); i.setStatus(f.status()); i.setNotes(f.notes()==null?"":f.notes().trim()); items.save(i);
  49 |     }
  50 |     public void deleteItem(String email,Long id) { var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();var i=ownedItem(id,u);study.findByItemId(id).forEach(s->s.setItem(null));items.delete(i); }
  51 | }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

Principal → current 사용자 → 신규/소유 일정 선택 → courseId가 있으면 본인 수업인지 확인 → kind·기한·우선순위·상태·메모 설정 → save.

- 요청: GET /items?kind=, /items/new?kind=&date=, /items/{id}/edit; POST /items, /items/{id}, /items/{id}/delete. kind, title, dueAt, priority, status, courseId, notes.
- 응답: 조회 200 HTML, 저장은 종류별 목록 302, 삭제 302 /items.
- DB 연결: WORK_ITEM, COURSE, APP_USER; 삭제 시 STUDY_SESSION.ITEM_ID 해제.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 종류별로 유사한 CRUD를 복제하지 않고 Kind enum으로 분류하는 구조로 해석할 수 있다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 과제·시험·할 일·개인 행사에 같은 소유권과 상태 규칙을 적용한다.
- 한계: 종류별로 매우 다른 속성이 늘면 단일 테이블과 Form이 복잡해질 수 있다. 목록 전체 로드 후 Java에서 필터링하며 일반 페이지네이션은 없다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF060["일정 입력"] --> NF061
 NF061["PlannerController"] --> NF062
 NF062["PlannerService"] --> NF063
 NF063["ItemRepository"] --> NF064
 NF064["WORK_ITEM"]
```

### 교수님께 설명하는 말

> 과제와 시험을 서로 다른 테이블에 저장하지 않고 WORK_ITEM에 kind를 두었습니다. 공통인 제목과 마감, 상태를 재사용합니다. 조회할 때는 일정 ID만 쓰지 않고 ownerId도 함께 조건에 넣어 다른 사람의 일정에 접근하지 못하게 합니다.

## F07 팀 생성 참가와 구성원 권한

### 목적

초대 코드로 팀에 참가하고 팀장과 팀원 권한을 구분한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [TeamController.java 21행](../../src/main/java/kr/ac/unilife/web/TeamController.java#L21) | 코드 참가 요청 |
| [TeamService.java 55행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L55) | 팀과 팀장 멤버십 생성 |
| [TeamService.java 61행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L61) | 초대 코드 정규화·행 잠금·중복 참가 검사 |
| [TeamService.java 28행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L28) | 팀 행 잠금과 소속 검사 |
| [TeamService.java 69행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L69) | 팀장 탈퇴 방지·담당자 해제 |

### 핵심 원문

[TeamService.java 61행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L61) · 원본 61–69행

```java
  61 |     public Long join(String email,String code) {
  62 |         AppUser user=accounts.current(email); Team t=teams.lockByInviteCode(code.trim().toUpperCase(Locale.ROOT)).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"참가 코드를 확인해 주세요."));
  63 |         if(!members.existsByTeamIdAndUserId(t.getId(),user.getId())) { TeamMember m=new TeamMember(); m.setTeam(t); m.setUser(user); members.saveAndFlush(m); }
  64 |         return t.getId();
  65 |     }
  66 |     public void remove(String email,Long teamId,Long userId) {
  67 |         AppUser user=accounts.current(email); Team t=writableTeam(teamId,user); owner(t,user); removeMember(t,userId);
  68 |     }
  69 |     private void removeMember(Team t,Long userId) {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

현재 계정 → 초대 코드 trim·대문자화 → lockByInviteCode → 기존 멤버 여부 검사 → 멤버십 저장. 수정·삭제·제거는 owner 검사 추가.

- 요청: POST /teams; name, deadline, description. POST /teams/join; code. 팀 수정·삭제·멤버 제거는 팀장 조건.
- 응답: 대부분 302 /teams/{id}, 팀 삭제·탈퇴는 302 /teams. 권한 오류 403 또는 비소속/미발견 404.
- DB 연결: TEAM, TEAM_MEMBER, APP_USER, TEAM_TASK

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 팀 소속을 별도 테이블로 분리해 N:M을 표현하고 공통 팀 행을 잠금 기준으로 삼는다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 중복 가입은 (team_id,user_id) UNIQUE로도 방지한다. 팀원 이탈 시 담당 작업을 미배정으로 바꾼다.
- 한계: 초대 코드는 입력 문자열이며 팀장 위임 API는 없다. 역할은 별도 멤버 role 컬럼 대신 TEAM.OWNER_ID로 판단한다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF070["팀 참가 폼"] --> NF071
 NF071["TeamController"] --> NF072
 NF072["TeamService"] --> NF073
 NF073["TeamRepository 및 MemberRepository"] --> NF074
 NF074["TEAM_MEMBER"]
```

### 교수님께 설명하는 말

> TEAM_MEMBER가 사용자와 팀 사이의 다대다 관계를 풀어줍니다. 팀장은 TEAM의 owner로 구분하고, 팀원 탈퇴와 작업 배정이 동시에 일어날 수 있어 쓰기 작업은 공통 팀 행을 잠그도록 되어 있습니다.

## F08 팀 작업 칸반 상태 댓글과 활동 이력

### 목적

담당자·마감·진행 상태를 관리하고 변경 당시 정보를 남긴다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [TeamService.java 79행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L79) | 현재 팀원만 담당자로 배정하고 작업·활동 저장 |
| [TeamService.java 86행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L86) | 진행 상태 변경 |
| [TeamService.java 87행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L87) | 댓글 활동 기록 |
| [TeamService.java 85행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L85) | 삭제 이력 저장 후 작업 삭제 |
| [TeamActivity.java 15행](../../src/main/java/kr/ac/unilife/domain/TeamActivity.java#L15) | 작업 ID·제목·행위자 스냅샷 |

### 핵심 원문

[TeamService.java 79행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L79) · 원본 79–85행

```java
  79 |     public void saveTask(String email,Long id,Long taskId,Forms.TaskForm f) {
  80 |         Team t=writableTeam(id,accounts.current(email)); TeamTask task=taskId==null?new TeamTask():tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);
  81 |         AppUser assignee=null;
  82 |         if(f.assigneeId()!=null) assignee=members.findByTeamIdAndUserId(id,f.assigneeId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"담당자는 현재 팀원만 선택할 수 있습니다.")).getUser();
  83 |         task.setTeam(t); task.setAssignee(assignee); task.setTitle(f.title().trim()); task.setDueDate(f.dueDate()); task.setPriority(f.priority()); task.setStatus(f.status()); tasks.saveAndFlush(task);activity.save(new TeamActivity(t,task,accounts.current(email).getName(),"UPDATED","작업 저장 · "+task.getStatus().getLabel()+" · 담당 "+(assignee==null?"미배정":assignee.getName()),clock.instant()));
  84 |     }
  85 |     public void deleteTask(String email,Long id,Long taskId) { writableTeam(id,accounts.current(email)); var task=tasks.findByIdAndTeamId(taskId,id).orElseThrow(TeamService::missing);activity.save(new TeamActivity(task.getTeam(),task,accounts.current(email).getName(),"DELETED","작업 삭제",clock.instant()));tasks.delete(task); }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

writableTeam 잠금·소속 확인 → 팀 작업 조회 → 배정 대상 멤버십 확인 → 저장·상태 변경 → TeamActivity 저장 → 트랜잭션 커밋.

- 요청: POST /teams/{id}/tasks[/{taskId}]; title, dueDate, priority, status, assigneeId. POST /teams/{id}/tasks/{task}/status; status. comments; body.
- 응답: 성공 302 /teams/{id}. 담당자가 현재 팀원이 아니면 400.
- DB 연결: TEAM_TASK, TEAM_ACTIVITY, TEAM_MEMBER, TEAM, APP_USER

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 작업과 멤버의 무결성을 서비스에서 확인하고 활동은 당시 이름·제목을 복사해 이력 의미를 유지한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 작업 삭제 후에도 활동 텍스트를 해석할 수 있다.
- 한계: TEAM_ACTIVITY.TASK_ID는 물리 FK가 아니다. 댓글은 별도 TASK_COMMENT 테이블이 아니라 활동 행이다. 모든 동시 편집의 최신성 충돌을 검출하는 @Version은 없다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF080["팀 작업 폼"] --> NF081
 NF081["TeamController 또는 EnhancementController"] --> NF082
 NF082["TeamService"] --> NF083
 NF083["TaskRepository 및 TeamActivityRepository"] --> NF084
 NF084["TEAM_TASK 및 TEAM_ACTIVITY"]
```

### 교수님께 설명하는 말

> 댓글은 별도 댓글 테이블이 아니라 TEAM_ACTIVITY에 기록합니다. 작업을 삭제해도 당시 제목과 작성자 이름은 남습니다. 그래서 작업 ID는 외래 키로 강제하지 않고 논리적 연결로 보관합니다.

## F09 팀 채팅 JSON 전송과 SSE 수신

### 목적

현재 팀원끼리 메시지를 저장하고 새 메시지를 수신한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [ChatController.java 29행](../../src/main/java/kr/ac/unilife/web/ChatController.java#L29) | JSON body 검증·201 응답 |
| [ChatService.java 31행](../../src/main/java/kr/ac/unilife/service/ChatService.java#L31) | 팀 쓰기 권한 확인 후 메시지 저장 |
| [ChatStreams.java 24행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L24) | 소속·세션·연결 수 제한 확인 |
| [ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44) | 1초마다 DB 조회 후 messages 이벤트 전송 |
| [chat.js 15행](../../src/main/resources/static/js/chat.js#L15) | ID 중복 방지와 textContent 출력 |

### 핵심 원문

[ChatStreams.java 44행](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L44) · 원본 44–57행

```java
  44 |     private void poll() {
  45 |         connections.forEach((emitter,c) -> {
  46 |             try {
  47 |                 if(!authenticated(c)) { connections.remove(emitter); emitter.complete(); return; }
  48 |                 var rows=chat.list(c.email,c.team,c.cursor,null);
  49 |                 if(!rows.isEmpty()) {
  50 |                     c.cursor=((Number)rows.getLast().get("id")).longValue();
  51 |                     emitter.send(SseEmitter.event().name("messages").id(Long.toString(c.cursor)).data(rows));
  52 |                 } else emitter.send(SseEmitter.event().comment("keepalive"));
  53 |             } catch(ResponseStatusException ex) { disconnect(emitter,true); }
  54 |             catch(Exception ex) { disconnect(emitter,false); }
  55 |         });
  56 |     }
  57 |     private void disconnect(SseEmitter emitter,boolean revoked) {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

POST 저장 → 1초 주기의 ChatStreams.poll이 계정 세션·팀 소속 재확인 → 최대 50개 새 메시지 조회 → SSE messages → 브라우저 render → 중복 ID 제거.

- 요청: POST /teams/{id}/messages; JSON {body} 및 X-CSRF-TOKEN. GET /teams/{id}/messages?after= 또는 before=. GET /teams/{id}/events?after= 및 Last-Event-ID.
- 응답: 전송 201 JSON, 목록 200 배열, 수신 text/event-stream. 화면 폼 대체 경로 POST /teams/{id}/chat.
- DB 연결: CHAT_MESSAGE, APP_USER, TEAM, TEAM_MEMBER

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** SSE는 서버에서 브라우저로 단방향 이벤트를 전달한다. 입력은 기존 HTTP POST와 결합하므로 별도 WebSocket 프로토콜 없이 구현할 수 있다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: DB 저장 메시지와 커서를 결합하여 재연결 후 이어받는다. 25초 emitter 수명과 100개 연결 제한이 명시되어 있다.
- 한계: 서버 내부는 DB 폴링이며 메시지 브로커·WebSocket이 아니다. 단일 메모리 연결 맵과 1초 폴링은 대규모 수평 확장에 한계가 있다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF090["chat.js POST"] --> NF091
 NF091["ChatController"] --> NF092
 NF092["ChatService"] --> NF093
 NF093["ChatRepository"] --> NF094
 NF094["CHAT_MESSAGE"]
```

### 교수님께 설명하는 말

> 채팅은 WebSocket이 아니라 POST와 SSE 조합입니다. 메시지는 먼저 DB에 저장하고 서버가 1초마다 새 행을 읽어 브라우저에 보냅니다. 연결 중에도 로그인 상태와 팀 소속을 다시 검사합니다.

## F10 통합 대시보드

### 목적

오늘 수업·마감·학습·팀 작업·학교 일정과 날씨를 요약한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [DashboardController.java 21행](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L21) | 여러 서비스의 사용자별 결과 취합 |
| [Views.java 10행](../../src/main/java/kr/ac/unilife/service/Views.java#L10) | 화면 표시용 Map 변환 |
| [dashboard.mustache 1행](../../src/main/resources/templates/dashboard.mustache#L1) | Mustache 화면과 위젯 표시 |

### 핵심 원문

[DashboardController.java 21행](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L21) · 원본 21–33행

```java
  21 |     @GetMapping("/") String dashboard(Principal p,Model m) {
  22 |         LocalDate today=LocalDate.now(clock);
  23 |         var weatherView=weather.view(p.getName());m.addAttribute("weather",weatherView);m.addAttribute("preferences",prefs.view(p.getName()));
  24 |         m.addAttribute("school",calendar.schoolSummary(p.getName(),today,today.plusDays(30)));
  25 |         var all=planner.items(p.getName(),null);
  26 |         var open=all.stream().filter(i -> !Boolean.TRUE.equals(i.get("done"))).toList();
  27 |         var todayStudy=study.list(p.getName()).stream().filter(s->today.toString().equals(s.get("date"))&&!Boolean.TRUE.equals(s.get("done"))).toList();m.addAttribute("studyToday",todayStudy);
  28 |         var dueToday=open.stream().filter(i->i.get("dueAt").toString().startsWith(today.toString())).toList();m.addAttribute("dueToday",dueToday);
  29 |         Long userId=accounts.current(p.getName()).getId();var teamWork=tasks.findByAssigneeIdOrderByDueDateAsc(userId).stream().filter(task->task.getStatus()!=kr.ac.unilife.domain.Progress.DONE&&!task.getDueDate().isAfter(today)&&members.existsByTeamIdAndUserId(task.getTeam().getId(),userId)).map(task->Views.map("title",task.getTitle(),"url","/teams/"+task.getTeam().getId())).toList();m.addAttribute("briefTeam",teamWork);
  30 |         m.addAttribute("briefSummary","오늘 마감 "+dueToday.size()+"개 · 학습 "+todayStudy.size()+"회 · 확인할 팀 작업 "+teamWork.size()+"개");
  31 |         m.addAttribute("today",today.format(DateTimeFormatter.ofPattern("M월 d일"))+" "+Views.DAYS.get(today.getDayOfWeek().getValue()-1));
  32 |         var todayClasses=planner.courses(p.getName()).stream().filter(c -> c.get("dayOfWeek").equals(today.getDayOfWeek().getValue())).toList();m.addAttribute("todayCourses",todayClasses);
  33 |         m.addAttribute("briefCourses",todayClasses.stream().filter(c->LocalTime.parse(c.get("endsAt").toString()).isAfter(LocalTime.now(clock))).limit(2).toList());
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

현재 KST 날짜·시간 → 사용자별 목록 → 미완료·오늘 마감·수업·배정 작업 필터 → 학교 및 날씨 결과 → Model → Mustache.

- 요청: GET /, 로그인 세션.
- 응답: 200 dashboard HTML. 별도의 대시보드 집계 REST endpoint는 없다.
- DB 연결: APP_USER, COURSE, WORK_ITEM, TEAM_MEMBER, TEAM_TASK, STUDY_SESSION, USER_PREFERENCES, UNIVERSITY 및 학사 캐시

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 기존 서비스의 개인·팀 조회를 재사용하여 한 화면의 Model에 모은 구성이다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 저장 데이터를 그대로 합산하므로 별도 집계 테이블과 동기화할 필요가 없다.
- 한계: 여러 서비스 호출과 일부 직접 Repository 접근이 Controller에 모여 있다. 목록 전체 조회 및 반복 호출의 비용은 데이터 증가 시 측정·개선할 필요가 있다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF100["GET 루트 경로"] --> NF101
 NF101["DashboardController"] --> NF102
 NF102["개인 팀 학습 학교 날씨 서비스"] --> NF103
 NF103["사용자별 저장소"] --> NF104
 NF104["Mustache HTML"]
```

### 교수님께 설명하는 말

> 대시보드는 별도 집계 테이블을 읽는 게 아니라 기존 개인·팀·학습 서비스를 호출해 화면 데이터를 만듭니다. 구현은 단순하지만 같은 데이터를 반복 조회할 여지가 있어 규모가 커지면 쿼리 수를 확인해야 합니다.

## F11 통합 캘린더와 JSON 이벤트 피드

### 목적

개인·수업·팀·학교·공휴일·학습 일정을 같은 달력으로 표시한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [CalendarController.java 29행](../../src/main/java/kr/ac/unilife/web/CalendarController.java#L29) | 최대 93일·필터·연도 검증과 no-store |
| [IntegratedCalendarService.java 78행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L78) | KST 시각 및 종일 end-exclusive 변환 |
| [IntegratedCalendarService.java 41행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L41) | 데이터 종류별 취합 |
| [calendar.js 49행](../../src/main/resources/static/js/calendar.js#L49) | 이전 요청 취소와 JSON 수신 |

### 핵심 원문

[IntegratedCalendarService.java 78행](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L78) · 원본 78–93행

```java
  78 |     public List<Map<String,Object>> feed(String email,LocalDate from,LocalDate until,String filter) {
  79 |         if(from==null||until==null||!until.isAfter(from)||until.isAfter(from.plusDays(93))||from.getYear()<1900||until.isAfter(LocalDate.of(2101,1,1))||!validFilter(filter)) throw new IllegalArgumentException("Invalid calendar range");
  80 |         var rows=collect(email,from,until.minusDays(1),filter,schoolSummary(email,from,until.minusDays(1)));
  81 |         Map<String,Map<String,Object>> unique=new LinkedHashMap<>();
  82 |         for(var event:rows) {
  83 |             boolean timed=event.get("startTime")!=null&&!event.get("startTime").toString().isBlank();
  84 |             String start=event.get("startDate").toString(),end=event.get("endDate").toString();
  85 |             Map<String,Object> result=Views.map("id",event.get("id"),"title",event.get("title"),"allDay",!timed,"start",timed?start+"T"+LocalTime.parse(event.get("startTime").toString())+"+09:00":start,
  86 |                 "url",event.get("url"),"classNames",List.of("calendar-kind-"+event.get("type")),"extendedProps",Views.map("type",event.get("type"),"typeLabel",event.get("typeLabel"),"description",event.get("description"),"official",event.get("official"),"mock",Boolean.TRUE.equals(event.get("mock")),"isHoliday",Boolean.TRUE.equals(event.get("isHoliday")),"readOnly",Set.of("school","holiday").contains(event.get("type").toString())));
  87 |             if(!timed) result.put("end",LocalDate.parse(end).plusDays(1).toString());
  88 |             else if(event.get("endTime")!=null&&!event.get("endTime").toString().isBlank()) result.put("end",end+"T"+LocalTime.parse(event.get("endTime").toString())+"+09:00");
  89 |             unique.putIfAbsent(result.get("id").toString(),result);
  90 |         }
  91 |         return List.copyOf(unique.values());
  92 |     }
  93 |     private static Map<String,Object> identified(Map<String,Object> event,String id,LocalTime start,LocalTime end) {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

기간·필터 검사 → 본인·팀·학교 데이터 취합 → ID 중복 제거 → 시간 일정 +09:00 → 종일 종료일 다음 날로 변환 → FullCalendar에 표시.

- 요청: GET /calendar?month=YYYY-MM&filter=all. GET /api/calendar/events?start=2026-12-01&end=2027-01-01&filter=all. 날짜는 설명용 가상 요청 예시.
- 응답: HTML 또는 JSON 배열 id,title,allDay,start,end,url,classNames,extendedProps. JSON은 no-store.
- DB 연결: COURSE, WORK_ITEM, TEAM, TEAM_MEMBER, TEAM_TASK, STUDY_SESSION, ACADEMIC_EVENT, UNIVERSITY_CALENDAR_SOURCE, HOLIDAY_YEAR_CACHE, APP_USER, UNIVERSITY

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** HTML 달력과 JSON 피드가 같은 수집 로직을 사용하여 표시 기준을 공유한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 기간은 시작 포함·끝 제외를 API 계약으로 정하고 UTC 오해를 줄이기 위해 KST offset을 명시한다.
- 한계: 조회는 최대 93일이며 drag-and-drop 수정은 editable:false다. 공식 일정은 읽기 전용이고 모든 학교를 자동 연동하지 않는다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF110["FullCalendar 조회 범위"] --> NF111
 NF111["CalendarController"] --> NF112
 NF112["IntegratedCalendarService"] --> NF113
 NF113["개인 팀 학교 공휴일 저장소"] --> NF114
 NF114["JSON 이벤트"]
```

### 교수님께 설명하는 말

> DB의 종일 일정 종료일은 포함하는 날짜지만 FullCalendar의 end는 제외입니다. 그래서 피드에서는 마지막 날의 다음 날을 end로 보냅니다. 시간이 있는 일정은 +09:00을 붙여 한국 시간이라는 점을 명시합니다.

## F12 공식 학사일정 동기화와 변경 이력

### 목적

지원하는 학교의 고정 공식 원문을 수집하고 조회용 캐시를 유지한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [UniversityCalendarProvider.java 6행](../../src/main/java/kr/ac/unilife/calendar/UniversityCalendarProvider.java#L6) | 학교별 제공자 인터페이스 |
| [CalendarSyncService.java 51행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L51) | 짧은 트랜잭션과 외부 수집 분리·해시 비교 |
| [CalendarSyncService.java 108행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L108) | 학년도별 외부 키 충돌 방지 |
| [OfficialSourceClient.java 44행](../../src/main/java/kr/ac/unilife/calendar/OfficialSourceClient.java#L44) | 고정 원문 주소 허용 목록 |
| [CalendarSyncLifecycle.java 12행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncLifecycle.java#L12) | KST 매일 04:00 예약 |
| [AcademicChangeService.java 10행](../../src/main/java/kr/ac/unilife/calendar/AcademicChangeService.java#L10) | 현재 대학 변경 이력 최대 100건 |

### 핵심 원문

[CalendarSyncService.java 51행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L51) · 원본 51–67행

```java
  51 |     public Result sync(Long sourceId,UniversityCalendarProvider.Period period) {
  52 |         ReentrantLock lock=locks.computeIfAbsent(sourceId,key->new ReentrantLock());
  53 |         if(!lock.tryLock())return new Result("SKIPPED_BUSY",0,0,0);
  54 |         try {
  55 |             Claim claim=transactions.execute(tx->{
  56 |                 UniversityCalendarSource s=sources.lockById(sourceId).orElseThrow();
  57 |                 Instant now=clock.instant();
  58 |                 if(!s.enabled||s.lastAttemptAt!=null&&(now.isBefore(s.lastAttemptAt.plusSeconds(cooldownSeconds))||"RUNNING".equals(s.syncStatus)&&now.isBefore(s.lastAttemptAt.plusSeconds(300))))return null;
  59 |                 UniversityCalendarProvider provider=providers.stream().filter(p->p.supports(s.university)&&p.getSourceMetadata().providerId().equals(s.sourceIdentifier)).findFirst().orElse(null);
  60 |                 if(provider==null)return null;
  61 |                 s.lastAttemptAt=now;s.syncStatus="RUNNING";
  62 |                 CalendarSyncRun run=new CalendarSyncRun();run.source=s;run.startedAt=now;run.status="RUNNING";runs.saveAndFlush(run);
  63 |                 return new Claim(s,provider,run.id);
  64 |             });
  65 |             if(claim==null)return new Result("SKIPPED_COOLDOWN_OR_DISABLED",0,0,0);
  66 |             try {
  67 |                 if(!claim.provider.validateSource())throw new IllegalStateException("Official source policy validation failed");
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

수집원 초기화 → 원천별 JVM 잠금 → DB 수집원 잠금·쿨다운 확보 → 원문 정책·데이터 검증 및 외부 요청 → DB 트랜잭션에서 비교·upsert·변경 이력 → 성공/실패 실행 기록.

- 요청: 사용자 수집 트리거 API는 없다. 스케줄러·시작 설정에서 syncAll을 호출하고 조회는 /calendar 및 /academic-changes.
- 응답: 내부 Result(status,fetched,created,updated), 화면에는 지원 상태·마지막 성공 시각·변경 내역.
- DB 연결: UNIVERSITY, UNIVERSITY_CALENDAR_SOURCE, ACADEMIC_EVENT, CALENDAR_SYNC_RUN, ACADEMIC_CHANGE

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 네트워크 요청을 짧은 DB 트랜잭션 밖에서 수행하는 구조는 외부 응답 대기 중 DB 잠금을 오래 유지하지 않는 효과가 있다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 실패·빈 결과에서 이전 정상 일정을 보존하고, 출처·해시·실행 결과를 따로 저장한다.
- 한계: 학교 원문 구조가 바뀌면 파서 수정이 필요하다. JVM ReentrantLock은 프로세스 간 공유되지 않으며 DB claim도 별도로 봐야 한다. 원문에서 사라진 일정을 자동 삭제하는 코드로 설명하면 안 된다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF120["예약 작업 또는 시작 설정"] --> NF121
 NF121["CalendarSyncService"] --> NF122
 NF122["학교별 Provider와 OfficialSourceClient"] --> NF123
 NF123["학사 저장소 트랜잭션"] --> NF124
 NF124["학사 캐시와 변경 이력"]
```

### 교수님께 설명하는 말

> 학사일정은 요청할 때마다 학교 사이트를 크롤링하지 않습니다. 배치가 공식 원문을 수집해 DB에 저장하고 화면은 캐시를 읽습니다. 수집이 실패하거나 결과가 비정상이면 기존 정상 일정을 유지하도록 했습니다.

## F13 특일정보 연간 캐시

### 목적

공휴일·기념일을 제공원·연도별로 보관하여 달력에서 읽는다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [HolidayService.java 26행](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L26) | 조회 요청은 DB만 사용 |
| [HolidayService.java 43행](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L43) | 외부 수집 후 별도 writer 저장 |
| [HolidayCacheWriter.java 12행](../../src/main/java/kr/ac/unilife/holiday/HolidayCacheWriter.java#L12) | 별도 Bean의 @Transactional 저장 |
| [HolidaySyncLifecycle.java 22행](../../src/main/java/kr/ac/unilife/holiday/HolidaySyncLifecycle.java#L22) | KST 04:15 현재·다음 연도 갱신 |

### 핵심 원문

[HolidayService.java 43행](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L43) · 원본 43–56행

```java
  43 |     public synchronized void syncYear(int year) {
  44 |         if (year < 1900 || year > 2100) throw new IllegalArgumentException("Invalid holiday year");
  45 |         if (!mockEnabled && !client.configured()) { attempts.put(year, "BLOCKED"); return; }
  46 |         try {
  47 |             List<HolidayView> events = mockEnabled ? mockEvents(year) : merge(client.fetchYear(year));
  48 |             String json = mapper.writeValueAsString(events);
  49 |             writer.replace(year, source(), json);
  50 |             attempts.put(year, mockEnabled ? "MOCK" : "VERIFIED");
  51 |             org.slf4j.LoggerFactory.getLogger(getClass()).info("Holiday cache sync succeeded: source={}, year={}, entries={}",source(),year,events.size());
  52 |         } catch (Exception ignored) {
  53 |             // Provider exceptions can contain credentials. Only a fixed public status escapes.
  54 |             attempts.put(year, "DEGRADED");
  55 |             org.slf4j.LoggerFactory.getLogger(getClass()).warn("Holiday cache sync failed: source={}, year={}",source(),year);
  56 |         }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

설정 여부 검사 → 연도 단위 수집 → 동일 날짜·제목 병합 → JSON 직렬화 → 제공원:연도 키로 교체 → 상태 표시.

- 요청: 직접 사용자 갱신 API 없음. 통합 캘린더에서 저장된 특일 캐시 조회.
- 응답: 날짜·제목·공휴일 여부·예시 여부와 상태 안내. 실제 키 값은 자료에서 제외.
- DB 연결: HOLIDAY_YEAR_CACHE

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 완전한 연간 결과를 단일 캐시 행에 보관하면 실패 시 이전 스냅샷을 유지하기 쉽다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: KASI와 MOCK 제공원을 분리하고 예시 데이터를 공식 일정으로 잘못 표시하지 않도록 검사한다.
- 한계: JSON 내부 이벤트에는 관계형 컬럼별 인덱스가 없다. 키 설정과 실제 최신 수집 성공은 코드 구현과 별도로 확인해야 한다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF130["KST 04시 15분 예약"] --> NF131
 NF131["HolidayService.syncYear"] --> NF132
 NF132["KasiHolidayClient"] --> NF133
 NF133["HolidayCacheWriter"] --> NF134
 NF134["HOLIDAY_YEAR_CACHE"]
```

### 교수님께 설명하는 말

> 공휴일은 HOLIDAY_YEAR_CACHE에 연도별 JSON으로 저장합니다. 원본 데이터의 관계형 정규화보다 캐시 교체를 우선한 구조라서 이벤트별 검색에는 한계가 있습니다. 예시 데이터와 공식 데이터를 구분하는 값도 별도로 확인합니다.

## F14 학습계획 CRUD와 공강 기반 자동 분할

### 목적

수업과 기존 학습 시간을 피해서 개인 학습 세션을 배치한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [StudyPlanService.java 27행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L27) | 소유권·같은 날·8시간·시간 충돌 검사 |
| [StudyPlanService.java 30행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L30) | 마감 전 7일·09~21시·15분 간격 탐색 |
| [StudyPlanService.java 34행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L34) | 여러 사용자 busy 구간에서 공강 계산 |
| [EnhancementController.java 22행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L22) | 분할 요청 DTO 처리 |

### 핵심 원문

[StudyPlanService.java 30행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L30) · 원본 30–32행

```java
  30 |  @Transactional public void generate(String email,Generate f){var u=accounts.current(email);users.lockById(u.getId()).orElseThrow();var item=items.findByIdAndOwnerId(f.itemId(),u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(item.getStatus()==Progress.DONE||!sessions.findByItemId(item.getId()).isEmpty())throw bad("완료했거나 이미 학습계획이 연결된 일정입니다.");if(f.minutes()<15||f.minutes()>120||f.parts()<1||f.parts()>8)throw bad("학습 분량을 확인해 주세요.");LocalDateTime now=LocalDateTime.now(clock);LocalDate today=now.toLocalDate();int count=0;for(LocalDate date=today;!date.isAfter(today.plusDays(6))&&count<f.parts();date=date.plusDays(1)){for(LocalDateTime at=date.atTime(9,0);!at.plusMinutes(f.minutes()).isAfter(date.atTime(21,0))&&count<f.parts();at=at.plusMinutes(15)){LocalDateTime end=at.plusMinutes(f.minutes());if(at.isBefore(now)||end.isAfter(item.getDueAt())||!free(u.getId(),at,end,null))continue;count++;String title=item.getTitle();title=title.substring(0,Math.min(title.length(),100))+" · "+count+"/"+f.parts();save(email,null,new Form(title,at,end,item.getId()));}}
  31 |   if(count!=f.parts())throw bad("마감 전 7일 이내 공강이 부족합니다. 분량을 줄이거나 직접 시간을 정해 주세요.");
  32 |  }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

사용자 행 잠금 → 본인 일정·완료/기존 계획 검사 → 오늘부터 7일간 09~21시를 15분씩 탐색 → 마감 이전·공강 확인 → 세션 저장 → 전체 분할 수 부족 시 예외로 롤백.

- 요청: POST /study-plan; title, startsAt, endsAt, itemId. generate; itemId, minutes 15~120, parts 1~8. 수정·done·delete 경로도 존재.
- 응답: 성공 302 /study-plan?saved; 시간 부족·중복 계획 등은 400.
- DB 연결: STUDY_SESSION, WORK_ITEM, COURSE, APP_USER

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 유한한 구간을 순차 탐색하는 규칙 기반 구현이므로 배정 과정을 코드로 추적하기 쉽다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 자동 생성 도중 실패하면 트랜잭션 전체가 롤백된다.
- 한계: 최적 시간표를 증명하는 최적화 알고리즘도 AI 생성도 아니다. 선택 범위·분량 제한이 있으며 개인 일정 자체는 busy 시간대 계산에 모두 포함되는 구조가 아니다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF140["학습 분할 폼"] --> NF141
 NF141["EnhancementController"] --> NF142
 NF142["StudyPlanService"] --> NF143
 NF143["수업 일정 학습 저장소"] --> NF144
 NF144["STUDY_SESSION"]
```

### 교수님께 설명하는 말

> 이 자동 분할은 AI가 아니라 규칙 기반입니다. 7일 동안 15분 단위 후보를 확인하고 수업과 기존 학습 세션을 피합니다. 요청한 횟수를 모두 배치하지 못하면 예외를 던져 중간 저장을 롤백합니다.

## F15 팀 공통 공강

### 목적

현재 팀원 모두의 수업·학습 세션을 피한 시간을 제시한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [TeamService.java 88행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L88) | 팀 소속 확인 후 현재 멤버 ID 수집 |
| [StudyPlanService.java 34행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L34) | 공통 공강 계산 |
| [EnhancementController.java 30행](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L30) | 날짜 검증 및 HTML 응답 |

### 핵심 원문

[StudyPlanService.java 34행](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L34) · 원본 34–41행

```java
  34 |  public List<Map<String,Object>> availabilityFor(List<Long> userIds,LocalDate date){
  35 |   List<LocalTime[]> busy=new ArrayList<>();
  36 |   for(Long id:userIds){for(var c:courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(id))if(c.getDayOfWeek()==date.getDayOfWeek().getValue())busy.add(new LocalTime[]{c.getStartsAt(),c.getEndsAt()});for(var s:sessions.findByOwnerIdOrderByStartsAtAsc(id))if(s.getStartsAt().toLocalDate().equals(date))busy.add(new LocalTime[]{s.getStartsAt().toLocalTime(),s.getEndsAt().toLocalTime()});}
  37 |   List<Map<String,Object>> gaps=new ArrayList<>();LocalDateTime begin=null;
  38 |   for(LocalDateTime at=date.atTime(9,0);!at.isAfter(date.atTime(21,0));at=at.plusMinutes(15)){LocalTime point=at.toLocalTime();boolean available=point.isBefore(LocalTime.of(21,0))&&busy.stream().noneMatch(b->point.isBefore(b[1])&&point.plusMinutes(15).isAfter(b[0]));if(available&&begin==null)begin=at;if(!available&&begin!=null){if(Duration.between(begin,at).toMinutes()>=30)gaps.add(Views.map("start",begin.toLocalTime().toString(),"end",at.toLocalTime().toString(),"minutes",Duration.between(begin,at).toMinutes()));begin=null;}}
  39 |   return gaps;
  40 |  }
  41 | }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

팀 소속 확인 → 멤버 목록 → 요일 수업·당일 학습 busy 수집 → 15분 단위 가능 여부 → 연속 30분 이상 합치기.

- 요청: GET /teams/{id}/availability?date=YYYY-MM-DD.
- 응답: 200 팀 공통 공강 HTML. 09~21시 범위, 30분 이상 구간.
- DB 연결: TEAM, TEAM_MEMBER, APP_USER, COURSE, STUDY_SESSION

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 개인과 팀이 동일 공강 계산 함수를 재사용한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 팀원별 상세 사유 대신 공통으로 가능한 구간을 출력한다.
- 한계: 교통 시간·휴식 선호·휴강 예외는 반영하지 않는다. WORK_ITEM 마감 시각 자체를 회의 불가능 구간으로 처리하지 않는다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF150["팀 날짜 선택"] --> NF151
 NF151["EnhancementController"] --> NF152
 NF152["TeamService 소속 검사"] --> NF153
 NF153["StudyPlanService"] --> NF154
 NF154["공통 공강 HTML"]
```

### 교수님께 설명하는 말

> 현재 팀원의 수업과 학습 세션을 합쳐 모두 비어 있는 구간을 계산합니다. 다만 마감 일정이나 이동 시간을 모두 고려한 일정 최적화로 설명하면 안 됩니다.

## F16 알림 파생과 읽음 상태

### 목적

마감·팀 배정·학습·학사 변경을 모아 사용자별 읽음을 표시한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [NotificationService.java 22행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L22) | 현재 데이터에서 알림 생성 |
| [NotificationService.java 44행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L44) | 사용자 잠금·유효 알림 키 확인·멱등 저장 |
| [NotificationService.java 53행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L53) | 중복 읽음 저장 방지 |
| [notifications.js 4행](../../src/main/resources/static/js/notifications.js#L4) | 30초 주기 배지 갱신 |

### 핵심 원문

[NotificationService.java 44행](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L44) · 원본 44–52행

```java
  44 |     @Transactional public void markRead(String email,String key) {
  45 |         AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow();
  46 |         if(list(email).stream().noneMatch(n -> n.get("key").equals(key))) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"알림을 찾을 수 없습니다.");
  47 |         saveReceipt(user,key);
  48 |     }
  49 |     @Transactional public void markAllRead(String email) {
  50 |         AppUser user=accounts.current(email); users.lockById(user.getId()).orElseThrow();
  51 |         for(var notice:list(email)) saveReceipt(user,notice.get("key").toString());
  52 |     }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

본인 설정·업무 조회 → 알림 key 생성 → 사용자 읽음 집합과 비교 → 화면/JSON. 읽음 POST는 키 유효성 확인 후 receipt 저장.

- 요청: GET /notifications?type=&unread=, /notifications/feed. POST /notifications/read; key. read-all은 추가 업무 필드 없음.
- 응답: HTML 또는 JSON {unread,notifications}; 읽음 처리 후 302 /notifications.
- DB 연결: NOTIFICATION_RECEIPT 및 사용자·개인 일정·팀 작업·학습·학사 변경·설정 테이블

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 알림 본문을 중복 저장하지 않고 현재 업무에서 파생하고 읽음만 저장하는 구조이다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: (user_id,event_key) UNIQUE와 사용자 잠금으로 중복 읽음을 방지한다.
- 한계: 모든 알림이 영구 메시지로 보관되는 것은 아니다. 업무 상태·마감이 바뀌면 알림 키가 달라질 수 있다. 푸시·SMS 마감 알림은 없다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF160["알림 조회"] --> NF161
 NF161["NotificationController"] --> NF162
 NF162["NotificationService"] --> NF163
 NF163["업무 목록과 ReceiptRepository"] --> NF164
 NF164["알림 목록 및 읽음"]
```

### 교수님께 설명하는 말

> 알림 테이블에 모든 알림 내용을 쌓는 방식은 아닙니다. 현재 업무에서 알림을 만들고, DB에는 어떤 알림을 읽었는지 사용자별 키만 저장합니다. 그래서 같은 일정도 마감이 바뀌면 새 알림으로 보일 수 있습니다.

## F17 화면 위젯과 알림 개인화

### 목적

사용자별 위젯 순서와 알림 표시 조건을 저장한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [PreferencesService.java 18행](../../src/main/java/kr/ac/unilife/service/PreferencesService.java#L18) | 위젯 허용 목록·중복 제거·기간 검증 |
| [UserPreferences.java 5행](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L5) | 사용자 ID를 직접 사용하는 PK |
| [PreferencesService.java 16행](../../src/main/java/kr/ac/unilife/service/PreferencesService.java#L16) | 저장되지 않은 설정의 기본 객체 |

### 핵심 원문

[PreferencesService.java 18행](../../src/main/java/kr/ac/unilife/service/PreferencesService.java#L18) · 원본 18–19행

```java
  18 |  @Transactional public void save(String email,Form f){List<String> keys=f.widgets()==null?List.of():f.widgets();if(keys.size()>WIDGETS.size()||!WIDGETS.keySet().containsAll(keys)||f.leadDays()<1||f.leadDays()>14)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"설정 값을 확인해 주세요.");Long id=accounts.current(email).getId();users.lockById(id).orElseThrow();var v=repo.findById(id).orElseGet(UserPreferences::new);v.setId(id);v.setLeadDays(f.leadDays());v.setWidgets(String.join(",",new LinkedHashSet<>(keys)));v.setDeadlineNotices(f.deadlineNotices());v.setTeamNotices(f.teamNotices());v.setStudyNotices(f.studyNotices());v.setAcademicNotices(f.academicNotices());repo.save(v);}
  19 | }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

허용 위젯과 기간 검사 → 현재 사용자 ID → 사용자 행 잠금 → 설정 조회/생성 → CSV 저장.

- 요청: GET/POST /preferences; leadDays 1~14, widgets 목록, 네 종류 Notices boolean.
- 응답: 200 HTML / 302 /preferences?saved.
- DB 연결: USER_PREFERENCES, APP_USER

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 소수의 고정 위젯에 대해 목록 문자열로 순서를 보관한 단순 구현으로 해석된다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: LinkedHashSet으로 입력 순서를 유지하면서 중복을 제거한다.
- 한계: ID에 APP_USER FK가 없고 위젯 CSV는 엄밀한 관계형 1NF 예외다. 브라우저 테마 설정은 이 테이블이 아니라 localStorage이다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF170["개인화 폼"] --> NF171
 NF171["EnhancementController"] --> NF172
 NF172["PreferencesService"] --> NF173
 NF173["PreferencesRepository"] --> NF174
 NF174["USER_PREFERENCES"]
```

### 교수님께 설명하는 말

> 개인화 설정의 PK는 사용자 ID를 그대로 넣지만 DB 외래 키는 없습니다. 위젯 순서는 CSV라서 구현은 간단하지만 위젯별 관계형 검색에는 불리합니다. 다크 모드는 별도로 브라우저에 저장합니다.

## F18 계정 복구 코드와 메일 링크

### 목적

현재 비밀번호로 복구 수단을 발급하고 이후 비밀번호를 재설정한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [RecoveryService.java 33행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L33) | 현재 비밀번호 확인 후 무작위 복구 코드 해시 저장 |
| [RecoveryService.java 47행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L47) | 만료·최신 상태·비밀번호 확인·일회 사용 |
| [RecoveryService.java 63행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L63) | 트랜잭션 완료 후 비동기 메일 전달 |
| [RecoveryRateLimiter.java 18행](../../src/main/java/kr/ac/unilife/service/RecoveryRateLimiter.java#L18) | 15분 메모리 요청 제한 |
| [recovery.js 2행](../../src/main/resources/static/js/recovery.js#L2) | URL fragment의 링크 코드 읽기 후 주소 정리 |

### 핵심 원문

[RecoveryService.java 47행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L47) · 원본 47–62행

```java
  47 |     private void reset(String secret,String password,String confirm,boolean link) {
  48 |         AccountService.validatePassword(password);
  49 |         if(!password.equals(confirm)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"새 비밀번호와 확인 값이 일치하지 않습니다.");
  50 |         String key=hashCode(secret);
  51 |         tx.executeWithoutResult(status -> {
  52 |             AccountRecovery found=(link?recoveries.findByResetTokenHash(key):recoveries.findByRecoveryCodeHash(key)).orElseThrow(RecoveryService::invalid);
  53 |             AppUser user=lockedUser(found.getUser().getId());
  54 |             AccountRecovery current=recoveries.findByUserId(user.getId()).orElseThrow(RecoveryService::invalid);
  55 |             entities.refresh(current);
  56 |             if(link) {
  57 |                 if(!key.equals(current.getResetTokenHash())||current.getResetExpiresAt()==null||!current.getResetExpiresAt().isAfter(clock.instant())) throw invalid();
  58 |             } else if(!key.equals(current.getRecoveryCodeHash())) throw invalid();
  59 |             user.setPasswordHash(encoder.encode(password)); user.setCredentialVersion(user.getCredentialVersion()+1);
  60 |             current.setRecoveryCodeHash(null); clearLink(current); recoveries.saveAndFlush(current);
  61 |         });
  62 |     }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

요청 제한 → 코드 또는 토큰 SHA-256 조회 → 사용자 잠금·refresh → 유효값·만료 검사 → 새 BCrypt 해시 → credentialVersion 증가 → 코드·링크 폐기 → 현재 세션 종료.

- 요청: POST /profile/recovery; currentPassword. /account/find-email; code. /account/forgot-password; email. /account/reset; token,password,confirmPassword. reset-with-code는 code 사용.
- 응답: 코드 발급·이메일 찾기·요청 결과 HTML 또는 재설정 후 302 /login?passwordReset. 메일 설정 미사용은 503.
- DB 연결: APP_USER, ACCOUNT_RECOVERY

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 높은 엔트로피의 무작위 복구 값은 해시만 보관하고 짧은 수명의 링크와 사용자 비밀번호 해시를 구분한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 재설정 후 기존 세션을 자격 버전으로 무효화하고 사용한 코드를 폐기한다.
- 한계: 실제 SMTP 설정·발송 성공은 이번 분석에서 재실행하지 않았다. 메모리 rate limiter는 다중 서버 전체에 공유되지 않는다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF180["복구 요청"] --> NF181
 NF181["RecoveryController"] --> NF182
 NF182["RecoveryService"] --> NF183
 NF183["사용자 잠금 및 RecoveryRepository"] --> NF184
 NF184["해시와 자격 버전 갱신"]
```

### 교수님께 설명하는 말

> 복구 코드는 SecureRandom으로 생성하고 DB에는 SHA-256 해시만 저장합니다. 비밀번호를 바꾸면 자격 버전을 올려 기존 세션도 검사에서 탈락하도록 합니다. 메일 발송은 외부 작업이므로 DB 트랜잭션과 분리합니다.

## F19 학교 지역 날씨 조회

### 목적

선택 대학의 대표 지역 좌표에 대한 Open-Meteo 예보를 표시한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [WeatherService.java 20행](../../src/main/java/kr/ac/unilife/weather/WeatherService.java#L20) | 학교 지역 조회·30분 캐시·이전 값 유지 |
| [WeatherClient.java 19행](../../src/main/java/kr/ac/unilife/weather/WeatherClient.java#L19) | 고정 날씨 API 요청·응답 제한 |
| [WeatherRegion.java 5행](../../src/main/java/kr/ac/unilife/weather/WeatherRegion.java#L5) | 대표 지역 좌표 |
| [WeatherController.java 12행](../../src/main/java/kr/ac/unilife/weather/WeatherController.java#L12) | 날씨 화면 |

### 핵심 원문

[WeatherService.java 20행](../../src/main/java/kr/ac/unilife/weather/WeatherService.java#L20) · 원본 20–32행

```java
  20 |     public Map<String,Object> view(String email) {
  21 |         var school=accounts.current(email).getUniversity();
  22 |         var region=WeatherRegion.find(school==null?null:school.getRegion());
  23 |         Map<String,Object> view=new LinkedHashMap<>();
  24 |         view.put("configured",region.isPresent()); view.put("available",false); view.put("stale",false);
  25 |         view.put("locationLabel",region.map(WeatherRegion::label).orElse("학교 지역 미설정"));
  26 |         view.put("sourceName","Open-Meteo 예보"); view.put("sourceUrl","https://open-meteo.com/");
  27 |         view.put("updatedAt",""); view.put("error",school==null?"설정에서 학교를 선택하면 학교 지역의 날씨를 볼 수 있어요.":"이 학교의 지역은 날씨 조회를 지원하지 않아요.");
  28 |         view.put("hasError",true); view.put("hasUpdatedAt",false);
  29 |         view.put("today",Map.of()); view.put("days",List.of());
  30 |         if(region.isEmpty()) return view;
  31 |         WeatherRegion point=region.get(); Instant now=clock.instant();
  32 |         Snapshot snapshot=cache.compute(point.name(),(key,old) -> {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

현재 대학 → WeatherRegion → 캐시 시도 시각 30분 검사 → API·응답 구조 확인 → 오늘 이후 최대 7일 표시 → 실패 시 기존 snapshot 처리.

- 요청: GET /weather 또는 대시보드 조회; 로그인 사용자 대학을 기준으로 지역 선택.
- 응답: 200 HTML. 미설정·지원 지역 없음·실패·이전 데이터 여부를 View에 포함.
- DB 연결: APP_USER, UNIVERSITY. 날씨 응답은 DB 테이블이 아니라 프로세스 메모리 캐시.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 대표 지역 좌표와 짧은 메모리 캐시는 개인 위치를 수집하지 않고 반복 네트워크 호출을 줄이는 효과가 있다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 실패와 오래된 데이터 상태를 화면에서 구분한다.
- 한계: 캠퍼스 정밀 관측이나 기상청 직접 API가 아니다. 서버 재시작 시 메모리 캐시가 사라진다. 현재 외부 API 가용성은 미검증이다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF190["날씨 화면"] --> NF191
 NF191["WeatherController"] --> NF192
 NF192["WeatherService"] --> NF193
 NF193["WeatherClient"] --> NF194
 NF194["Open-Meteo 예보"]
```

### 교수님께 설명하는 말

> 날씨는 학교가 속한 대표 지역의 Open-Meteo 예보입니다. 사용자 GPS를 수집하거나 캠퍼스 현장 관측을 하는 것은 아닙니다. 30분 캐시가 있고 갱신 실패 상태를 화면에 전달합니다.

## F20 로컬 AI 학습 추천

### 목적

본인의 미완료 일정 일부에 대해 참고용 행동을 추천한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [RecommendationService.java 22행](../../src/main/java/kr/ac/unilife/service/RecommendationService.java#L22) | 미완료 일정 최대 15개로 입력 제한 |
| [RecommendationService.java 26행](../../src/main/java/kr/ac/unilife/service/RecommendationService.java#L26) | 동시 실행 1개와 사용자별 쿨다운 |
| [OllamaClient.java 20행](../../src/main/java/kr/ac/unilife/service/OllamaClient.java#L20) | 루프백 HTTP와 모델 이름 제한 |
| [OllamaClient.java 51행](../../src/main/java/kr/ac/unilife/service/OllamaClient.java#L51) | 허용 일정 ID·중복·분량·문자열 검증 |

### 핵심 원문

[RecommendationService.java 26행](../../src/main/java/kr/ac/unilife/service/RecommendationService.java#L26) · 원본 26–38행

```java
  26 |     public Map<String,Object> generate(String email) {
  27 |         var items=inputs(email);
  28 |         if(items.isEmpty()) return Views.map("empty",true);
  29 |         if(!generating.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"다른 추천을 생성 중입니다. 잠시 후 다시 시도해 주세요.");
  30 |         try {
  31 |             Instant now=clock.instant(); Instant last=recent.get(email);
  32 |             if(last!=null&&last.plusSeconds(cooldown).isAfter(now)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"추천은 30초 간격으로 생성할 수 있어요.");
  33 |             recent.entrySet().removeIf(e -> e.getValue().plusSeconds(Math.max(30,cooldown)).isBefore(now));
  34 |             recent.put(email,now);
  35 |             return ollama.generate(items,LocalDateTime.now(clock).toString());
  36 |         } finally { generating.release(); }
  37 |     }
  38 | }
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

미완료 일정 15개 → Semaphore 허용 → 사용자 쿨다운 → 로컬 /api/generate → JSON 파싱 → 허용 일정 ID·중복·분량 검증 → 화면.

- 요청: GET/POST /recommendations. POST에는 로그인 세션·CSRF만 요구하며 사용자 일정은 서버에서 조회.
- 응답: 200 추천 HTML 또는 비어 있음 안내. 대기 제한 429, 연결 오류 503, 시간 초과 504, 형식 오류 502.
- DB 연결: WORK_ITEM, APP_USER 및 표시용 수업 관계. 추천 결과를 저장하거나 일정을 자동 수정하지 않는다.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 원격 클라우드로 전환하지 않고 로컬 모델 호출 범위와 출력 형태를 좁힌 코드이다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 모델 출력이 본인 일정 ID 집합 밖을 참조하면 거절한다. 자동 저장 권한을 주지 않는다.
- 한계: 추천의 실제 학습 효과를 검증하지 않았다. 입력 프롬프트의 더 엄격한 문장 길이와 코드 검증 상한은 서로 다르므로 동일하다고 설명하지 않는다. 로컬 Ollama 가용성은 별도다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF200["추천 요청"] --> NF201
 NF201["RecommendationController"] --> NF202
 NF202["RecommendationService"] --> NF203
 NF203["OllamaClient"] --> NF204
 NF204["로컬 qwen3 8b"]
```

### 교수님께 설명하는 말

> AI 추천은 이미 저장된 본인 미완료 일정 일부만 로컬 Ollama로 보냅니다. 응답은 그대로 믿지 않고 일정 ID와 중복, 분량을 검사합니다. 추천은 화면에 보여줄 뿐 실제 일정을 자동 변경하지 않습니다.

## F21 운영 상태와 배포 소스 열람

### 목적

지정 관리자에게 상태를 보여주고 로그인 사용자에게 허용된 배포 소스 스냅샷을 제공한다.

### 관련 파일과 함수별 역할

| 실제 위치 | 함수 또는 코드의 역할 |
| --- | --- |
| [OperationsService.java 17행](../../src/main/java/kr/ac/unilife/service/OperationsService.java#L17) | 관리자 allowlist·고정 select 1·수집 상태 |
| [SourceController.java 18행](../../src/main/java/kr/ac/unilife/web/SourceController.java#L18) | 경로 검색과 허용 파일 조회 |
| [SourceLibrary.java 20행](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L20) | JAR 내 site-sources.zip 읽기 |
| [SourceLibrary.java 42행](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L42) | 경로와 확장자 허용 목록 |
| [SourceLibrary.java 54행](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L54) | 민감 형태 마스킹 |

### 핵심 원문

[SourceLibrary.java 42행](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L42) · 원본 42–54행

```java
  42 |     public static boolean allowed(String path) {
  43 |         if(path==null||path.contains("\\")||path.startsWith("/")||Arrays.asList(path.split("/")).contains("..")||Arrays.stream(path.split("/")).anyMatch(p->p.startsWith(".")))return false;
  44 |         return path.matches("src/(main|test)/java/.+\\.java")
  45 |             ||path.matches("src/main/resources/templates/.+\\.mustache")
  46 |             ||path.matches("src/main/resources/static/css/.+\\.css")
  47 |             ||path.matches("src/main/resources/static/js/.+\\.(js|json|md)")
  48 |             ||path.matches("src/main/resources/application[^/]*\\.properties")
  49 |             ||path.equals("src/main/resources/university-catalog.csv")
  50 |             ||path.matches("src/test/js/.+\\.cjs")||path.matches("src/test/python/.+\\.py")
  51 |             ||path.matches("scripts/[^/]+\\.(py|sh|gradle|cjs)")
  52 |             ||Set.of("build.gradle","settings.gradle","gradle.properties","gradlew","gradlew.bat","gradle/wrapper/gradle-wrapper.properties").contains(path);
  53 |     }
  54 |     static String redact(String text) {
```

행 번호는 설명용이며 코드의 일부가 아니다. 긴 한 줄 메서드는 원본 형식을 유지했다.

### 실행 순서와 데이터

운영은 allowed 계정 ID 확인 후 읽기 조회. 소스는 빌드 시 ZIP → 클래스패스 스냅샷 로드 → 허용 경로 검색 → 마스킹된 텍스트 출력.

- 요청: GET /operations는 지정 관리자, GET /source?q=&file=는 로그인 사용자. 수집 실행·서버 제어 API는 없다.
- 응답: 200 상태 HTML/소스 HTML. 관리자 미지정 또는 비관리자 403, 허용 파일 미발견 404.
- DB 연결: 운영: 사용자·수집원·실행·특일 캐시. 소스 뷰어는 DB 파일이나 런타임 디렉터리를 열지 않는다.

### 구현 방식의 효과와 한계

**코드에 근거한 해석:** 라이브 파일 시스템 경로를 사용자 입력과 결합하지 않고 빌드 스냅샷만 제공해 읽기 범위를 한정한다. 작성자의 실제 선택 동기는 확인하지 않았다.

- 장점: 운영 쓰기 API가 없고 소스 뷰어는 키·DB·로그를 포함하지 않도록 허용 목록을 둔다.
- 한계: 로그인 사용자에게 코드 공개 범위가 넓다. 마스킹 정규식만으로 모든 비밀이 안전하다고 증명할 수는 없다. 관리자 목록의 실제 값은 조사·공개하지 않았다.

### 데이터 처리 흐름

```mermaid
flowchart TD
 NF210["인증된 조회"] --> NF211
 NF211["Controller"] --> NF212
 NF212["OperationsService 또는 SourceLibrary"] --> NF213
 NF213["메타데이터 또는 JAR 번들"] --> NF214
 NF214["HTML"]
```

### 교수님께 설명하는 말

> 소스 뷰어는 사용자가 입력한 경로로 서버 파일을 직접 여는 기능이 아닙니다. 배포할 때 만든 허용 목록 ZIP만 읽습니다. 운영 상태 화면도 지정된 관리자에게만 열리고 서버를 수정하는 기능은 없습니다.

## 운영 Java 파일 전수 색인

총 97개. getter/setter는 상태 접근, 생성자는 의존성·초기값 구성으로 읽는다. 핵심 업무 함수의 자세한 실행 순서는 위 F01–F21과 연결한다.

| 파일 | 역할 | 함수 위치 색인 |
| --- | --- | --- |
| [UniversityLifeApplication.java](../../src/main/java/kr/ac/unilife/UniversityLifeApplication.java#L1) | Spring Boot 진입점 | `main` L6 |
| [calendar/AcademicCalendarService.java](../../src/main/java/kr/ac/unilife/calendar/AcademicCalendarService.java#L1) | 공식 학사일정 저장·수집·조회 | `schoolSummary` L12, `label` L19 |
| [calendar/AcademicChange.java](../../src/main/java/kr/ac/unilife/calendar/AcademicChange.java#L1) | ACADEMIC_CHANGE 학사일정 변경 이력 Entity | `getId` L13 |
| [calendar/AcademicChangeRepository.java](../../src/main/java/kr/ac/unilife/calendar/AcademicChangeRepository.java#L1) | AcademicChange 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findTop100ByUniversityIdOrderByIdDesc` L4 |
| [calendar/AcademicChangeService.java](../../src/main/java/kr/ac/unilife/calendar/AcademicChangeService.java#L1) | 공식 학사일정 동기화와 변경 이력 처리 | `list` L10 |
| [calendar/AcademicEvent.java](../../src/main/java/kr/ac/unilife/calendar/AcademicEvent.java#L1) | ACADEMIC_EVENT 공식 학사일정 Entity | `getId` L21, `getTitle` L21, `getStartDate` L21, `getEndDate` L21, `getContentHash` L21, `getLastSeenAt` L21 |
| [calendar/AcademicEventRepository.java](../../src/main/java/kr/ac/unilife/calendar/AcademicEventRepository.java#L1) | AcademicEvent 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findBySourceIdAndExternalKey` L7, `findBySourceId` L9, `countByUniversityId` L10 |
| [calendar/CalendarSourceRepository.java](../../src/main/java/kr/ac/unilife/calendar/CalendarSourceRepository.java#L1) | UniversityCalendarSource 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findBySourceIdentifier` L7, `findByUniversityId` L8, `findByEnabledTrue` L9 |
| [calendar/CalendarSyncLifecycle.java](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncLifecycle.java#L1) | 학사 시작·04:00 배치 연결 | `ready` L11, `daily` L12 |
| [calendar/CalendarSyncRun.java](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncRun.java#L1) | CALENDAR_SYNC_RUN 학사 수집 실행 Entity | `getSchoolName` L12, `getStartedAt` L12, `getFinishedAt` L12, `getFetchedCount` L12, `getStatus` L13, `getCreatedCount` L13, `getUpdatedCount` L13, `getErrorSummary` L13 |
| [calendar/CalendarSyncRunRepository.java](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncRunRepository.java#L1) | CalendarSyncRun 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findTop20ByOrderByIdDesc` L3 |
| [calendar/CalendarSyncService.java](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncService.java#L1) | 공식 학사일정 동기화와 변경 이력 처리 | `Result` L26, `initializeSources` L30, `syncAll` L45, `sync` L51, `reconcileSourceCohorts` L108, `sourceYear` L148, `validate` L151, `snapshot` L156, `Claim` L160 |
| [calendar/KoreaCalendarProvider.java](../../src/main/java/kr/ac/unilife/calendar/KoreaCalendarProvider.java#L1) | 고려대 등록 학사 원문 제공자 | `supports` L20, `getSourceMetadata` L21, `validateSource` L22, `fetchEvents` L23, `semesterPage` L38, `RawEvent` L62, `parseSemester` L63, `options` L108, `attributes` L120, `text` L127 |
| [calendar/OfficialCalendarProvider.java](../../src/main/java/kr/ac/unilife/calendar/OfficialCalendarProvider.java#L1) | 동양미래대·연세대 공식 학사 파싱 | `supports` L32, `getSourceMetadata` L35, `validateSource` L36, `fetchEvents` L39, `element` L114, `hash` L119 |
| [calendar/OfficialSourceClient.java](../../src/main/java/kr/ac/unilife/calendar/OfficialSourceClient.java#L1) | 학교 원문 허용 주소·robots·응답 제한 | `Cached` L33, `validatePolicy` L36, `fetchPage` L55, `fetchYear` L63, `request` L70, `Rule` L104, `Group` L105, `getBody` L151, `onSubscribe` L152, `onNext` L153, `onError` L162, `onComplete` L163 |
| [calendar/SnuCalendarProvider.java](../../src/main/java/kr/ac/unilife/calendar/SnuCalendarProvider.java#L1) | 서울대 공식 학사 원문 제공자 | `supports` L22, `getSourceMetadata` L23, `validateSource` L24, `fetchEvents` L25, `date` L64, `plain` L73 |
| [calendar/UniversityCalendarProvider.java](../../src/main/java/kr/ac/unilife/calendar/UniversityCalendarProvider.java#L1) | 학사 제공자 계약과 기간·원문 이벤트 record | `Period` L7, `if` L9, `supports` L12, `fetchEvents` L13, `validateSource` L14, `getSourceMetadata` L15 |
| [calendar/UniversityCalendarSource.java](../../src/main/java/kr/ac/unilife/calendar/UniversityCalendarSource.java#L1) | UNIVERSITY_CALENDAR_SOURCE 학사일정 수집원 Entity | `getId` L15, `getUniversity` L15, `getLastSuccessfulSyncAt` L15, `getSyncStatus` L15, `isEnabled` L15 |
| [config/AccountPrincipal.java](../../src/main/java/kr/ac/unilife/config/AccountPrincipal.java#L1) | DB 사용자에서 Security 사용자 생성 | `getCredentialVersion` L15 |
| [config/CalendarStyleNonceFilter.java](../../src/main/java/kr/ac/unilife/config/CalendarStyleNonceFilter.java#L1) | 캘린더 스타일 nonce와 CSP 구성 | `doFilterInternal` L18 |
| [config/CredentialVersionFilter.java](../../src/main/java/kr/ac/unilife/config/CredentialVersionFilter.java#L1) | 인증된 세션의 자격 버전 검사 | `doFilterInternal` L14 |
| [config/DemoData.java](../../src/main/java/kr/ac/unilife/config/DemoData.java#L1) | demo 프로필 샘플 초기화. 운영에서 실행하지 않음 | `run` L27 |
| [config/PublicConfig.java](../../src/main/java/kr/ac/unilife/config/PublicConfig.java#L1) | public 프로필 HTTPS URL 조건 검사 | 타입·record·enum 선언 및 생성자 중심 |
| [config/SecurityConfig.java](../../src/main/java/kr/ac/unilife/config/SecurityConfig.java#L1) | 인증·경로 권한·보안 필터 체인 | 타입·record·enum 선언 및 생성자 중심 |
| [config/TimeConfig.java](../../src/main/java/kr/ac/unilife/config/TimeConfig.java#L1) | 업무 Clock·시간대 Bean | 타입·record·enum 선언 및 생성자 중심 |
| [domain/AccountRecovery.java](../../src/main/java/kr/ac/unilife/domain/AccountRecovery.java#L1) | ACCOUNT_RECOVERY 계정 복구 Entity | `getId` L16, `getUser` L17, `setUser` L18, `getRecoveryCodeHash` L19, `setRecoveryCodeHash` L20, `getResetTokenHash` L21, `setResetTokenHash` L22, `getResetExpiresAt` L23, `setResetExpiresAt` L24 |
| [domain/AppUser.java](../../src/main/java/kr/ac/unilife/domain/AppUser.java#L1) | APP_USER 사용자 Entity | `getCredentialVersion` L19, `setCredentialVersion` L20, `getUniversity` L24, `setUniversity` L25, `getId` L27, `getEmail` L28, `setEmail` L29, `getPasswordHash` L30, `setPasswordHash` L31, `getName` L32, `setName` L33 |
| [domain/ChatMessage.java](../../src/main/java/kr/ac/unilife/domain/ChatMessage.java#L1) | CHAT_MESSAGE 채팅 메시지 Entity | `getId` L20, `getTeam` L21, `setTeam` L22, `getSender` L23, `setSender` L24, `getBody` L25, `setBody` L26, `getSentAt` L27, `setSentAt` L28 |
| [domain/ChatRepository.java](../../src/main/java/kr/ac/unilife/domain/ChatRepository.java#L1) | ChatMessage 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findTop50ByTeamIdOrderByIdDesc` L4, `findTop50ByTeamIdAndIdGreaterThanOrderByIdAsc` L5, `findTop50ByTeamIdAndIdLessThanOrderByIdDesc` L6, `deleteByTeamId` L7 |
| [domain/Course.java](../../src/main/java/kr/ac/unilife/domain/Course.java#L1) | COURSE 수업 Entity | `getId` L24, `getOwner` L25, `setOwner` L26, `getTitle` L27, `setTitle` L28, `getDayOfWeek` L29, `setDayOfWeek` L30, `getStartsAt` L31, `setStartsAt` L32, `getEndsAt` L33, `setEndsAt` L34, `getLocation` L35, `setLocation` L36 |
| [domain/CourseRepository.java](../../src/main/java/kr/ac/unilife/domain/CourseRepository.java#L1) | Course 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByOwnerIdOrderByDayOfWeekAscStartsAtAsc` L4, `findByIdAndOwnerId` L5 |
| [domain/ItemRepository.java](../../src/main/java/kr/ac/unilife/domain/ItemRepository.java#L1) | WorkItem 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByOwnerIdOrderByDueAtAsc` L4, `findByIdAndOwnerId` L5, `findByCourseId` L6 |
| [domain/Kind.java](../../src/main/java/kr/ac/unilife/domain/Kind.java#L1) | 일정의 종류 enum | `getLabel` L6 |
| [domain/MemberRepository.java](../../src/main/java/kr/ac/unilife/domain/MemberRepository.java#L1) | TeamMember 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `existsByTeamIdAndUserId` L4, `findByTeamIdOrderByIdAsc` L5, `findByUserIdOrderByIdDesc` L6, `findByTeamIdAndUserId` L7, `deleteByTeamId` L8 |
| [domain/NotificationReceipt.java](../../src/main/java/kr/ac/unilife/domain/NotificationReceipt.java#L1) | NOTIFICATION_RECEIPT 알림 읽음 Entity | `getId` L16, `getUser` L17, `setUser` L18, `getEventKey` L19, `setEventKey` L20 |
| [domain/PreferencesRepository.java](../../src/main/java/kr/ac/unilife/domain/PreferencesRepository.java#L1) | 설정 또는 도메인 지원 | 타입·record·enum 선언 및 생성자 중심 |
| [domain/Priority.java](../../src/main/java/kr/ac/unilife/domain/Priority.java#L1) | 일정의 우선순위 enum | `getLabel` L6 |
| [domain/Progress.java](../../src/main/java/kr/ac/unilife/domain/Progress.java#L1) | 일정의 진행 상태 enum | `getLabel` L6 |
| [domain/ReceiptRepository.java](../../src/main/java/kr/ac/unilife/domain/ReceiptRepository.java#L1) | NotificationReceipt 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByUserId` L4, `existsByUserIdAndEventKey` L5 |
| [domain/RecoveryRepository.java](../../src/main/java/kr/ac/unilife/domain/RecoveryRepository.java#L1) | AccountRecovery 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByUserId` L5, `findByRecoveryCodeHash` L6, `findByResetTokenHash` L7 |
| [domain/StudySession.java](../../src/main/java/kr/ac/unilife/domain/StudySession.java#L1) | STUDY_SESSION 학습 세션 Entity | `getId` L12, `getOwner` L12, `setOwner` L12, `getItem` L13, `setItem` L13, `getTitle` L14, `setTitle` L14, `getStartsAt` L15, `setStartsAt` L15, `getEndsAt` L16, `setEndsAt` L16, `isDone` L17, `setDone` L17 |
| [domain/StudySessionRepository.java](../../src/main/java/kr/ac/unilife/domain/StudySessionRepository.java#L1) | StudySession 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByOwnerIdOrderByStartsAtAsc` L5, `findByIdAndOwnerId` L6, `findByItemId` L7 |
| [domain/TaskRepository.java](../../src/main/java/kr/ac/unilife/domain/TaskRepository.java#L1) | TeamTask 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByTeamIdOrderByDueDateAsc` L4, `findByIdAndTeamId` L5, `findByTeamIdAndAssigneeId` L6, `findByAssigneeIdOrderByDueDateAsc` L7, `deleteByTeamId` L8 |
| [domain/Team.java](../../src/main/java/kr/ac/unilife/domain/Team.java#L1) | TEAM 팀 Entity | `getId` L22, `getOwner` L23, `setOwner` L24, `getInviteCode` L25, `setInviteCode` L26, `getName` L27, `setName` L28, `getDeadline` L29, `setDeadline` L30, `getDescription` L31, `setDescription` L32 |
| [domain/TeamActivity.java](../../src/main/java/kr/ac/unilife/domain/TeamActivity.java#L1) | TEAM_ACTIVITY 팀 활동 이력 Entity | `getTaskId` L16, `getActor` L16, `getTaskTitle` L16, `getKind` L16, `getBody` L16, `getCreatedAt` L16 |
| [domain/TeamActivityRepository.java](../../src/main/java/kr/ac/unilife/domain/TeamActivityRepository.java#L1) | 설정 또는 도메인 지원 | `findTop100ByTeamIdOrderByIdDesc` L4, `deleteByTeamId` L5 |
| [domain/TeamMember.java](../../src/main/java/kr/ac/unilife/domain/TeamMember.java#L1) | TEAM_MEMBER 팀 구성원 Entity | `getId` L16, `getTeam` L17, `setTeam` L18, `getUser` L19, `setUser` L20 |
| [domain/TeamRepository.java](../../src/main/java/kr/ac/unilife/domain/TeamRepository.java#L1) | Team 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByInviteCode` L4, `lockById` L7, `lockByInviteCode` L10 |
| [domain/TeamTask.java](../../src/main/java/kr/ac/unilife/domain/TeamTask.java#L1) | TEAM_TASK 팀 작업 Entity | `getId` L24, `getTeam` L25, `setTeam` L26, `getAssignee` L27, `setAssignee` L28, `getTitle` L29, `setTitle` L30, `getDueDate` L31, `setDueDate` L32, `getPriority` L33, `setPriority` L34, `getStatus` L35, `setStatus` L36 |
| [domain/University.java](../../src/main/java/kr/ac/unilife/domain/University.java#L1) | UNIVERSITY 대학 Entity | `updateCatalogDetails` L26, `getId` L32, `getCatalogKey` L33, `getOfficialCode` L34, `getName` L35, `getCampusName` L36, `getRegion` L37, `getSchoolType` L38, `setSchoolType` L39, `getOfficialWebsite` L43, `getHasOfficialWebsite` L44, `getCalendarSourceUrl` L51, `getCalendarSupportStatus` L52, `setCalendarSupportStatus` L53, `getCreatedAt` L57, `getUpdatedAt` L58, `getDisplayName` L59, `getCalendarSupportLabel` L60 |
| [domain/UniversityRepository.java](../../src/main/java/kr/ac/unilife/domain/UniversityRepository.java#L1) | University 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByCatalogKey` L10, `search` L12, `search` L13 |
| [domain/UserPreferences.java](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L1) | USER_PREFERENCES 사용자 개인화 Entity | `getId` L9, `setId` L9, `getLeadDays` L10, `setLeadDays` L10, `getWidgets` L11, `setWidgets` L11, `isDeadlineNotices` L12, `setDeadlineNotices` L12, `isTeamNotices` L13, `setTeamNotices` L13, `isStudyNotices` L14, `setStudyNotices` L14, `isAcademicNotices` L15, `setAcademicNotices` L15 |
| [domain/UserRepository.java](../../src/main/java/kr/ac/unilife/domain/UserRepository.java#L1) | AppUser 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findByEmail` L5, `existsByEmail` L6, `lockById` L9 |
| [domain/WorkItem.java](../../src/main/java/kr/ac/unilife/domain/WorkItem.java#L1) | WORK_ITEM 개인 일정 Entity | `getId` L28, `getOwner` L29, `setOwner` L30, `getCourse` L31, `setCourse` L32, `getKind` L33, `setKind` L34, `getTitle` L35, `setTitle` L36, `getDueAt` L37, `setDueAt` L38, `getPriority` L39, `setPriority` L40, `getStatus` L41, `setStatus` L42, `getNotes` L43, `setNotes` L44 |
| [holiday/HolidayCacheWriter.java](../../src/main/java/kr/ac/unilife/holiday/HolidayCacheWriter.java#L1) | 별도 트랜잭션 연간 특일 캐시 저장 | `replace` L12 |
| [holiday/HolidayService.java](../../src/main/java/kr/ac/unilife/holiday/HolidayService.java#L1) | 특일정보 연간 캐시 처리 | `HolidayView` L14, `events` L26, `syncYear` L43, `status` L58, `source` L77, `merge` L78, `mockEvents` L91 |
| [holiday/HolidaySyncLifecycle.java](../../src/main/java/kr/ac/unilife/holiday/HolidaySyncLifecycle.java#L1) | 특일 시작·04:15 배치 연결 | `ready` L21, `daily` L23, `syncCurrentAndNextYear` L24 |
| [holiday/HolidayYearCache.java](../../src/main/java/kr/ac/unilife/holiday/HolidayYearCache.java#L1) | HOLIDAY_YEAR_CACHE 연간 특일 캐시 Entity | `getCacheYear` L20, `getSource` L21, `getEventsJson` L22, `getFetchedAt` L23 |
| [holiday/HolidayYearCacheRepository.java](../../src/main/java/kr/ac/unilife/holiday/HolidayYearCacheRepository.java#L1) | HolidayYearCache 영속성 저장소; 파생 조회·명시 JPQL·잠금 조건 확인 | `findBySourceAndCacheYearBetween` L7, `existsBySource` L8 |
| [holiday/KasiHolidayClient.java](../../src/main/java/kr/ac/unilife/holiday/KasiHolidayClient.java#L1) | 일정의 허용값 enum | `operation` L37, `Item` L39, `configured` L47, `fetchYear` L48, `required` L125, `integer` L130, `xml` L135, `error` L144, `fatalError` L145, `child` L163, `optionalChild` L168, `getBody` L182, `onSubscribe` L183, `onNext` L184, `onError` L191, `onComplete` L192 |
| [service/AccountService.java](../../src/main/java/kr/ac/unilife/service/AccountService.java#L1) | 회원가입과 비밀번호 저장 처리 | `register` L20, `current` L29, `validatePassword` L32, `validSession` L36, `updateProfile` L42 |
| [service/ChatService.java](../../src/main/java/kr/ac/unilife/service/ChatService.java#L1) | 팀 채팅 JSON 전송과 SSE 수신 처리 | `validSession` L22, `list` L23, `send` L31, `view` L36 |
| [service/ChatStreams.java](../../src/main/java/kr/ac/unilife/service/ChatStreams.java#L1) | SSE 연결·폴링·세션 검사·종료 | `open` L24, `authenticated` L38, `poll` L44, `disconnect` L57 |
| [service/IntegratedCalendarService.java](../../src/main/java/kr/ac/unilife/service/IntegratedCalendarService.java#L1) | 통합 캘린더와 JSON 이벤트 피드 처리 | `validFilter` L27, `month` L28, `collect` L41, `holidayStatus` L76, `feed` L78, `identified` L93, `schoolSummary` L96, `matches` L102, `inRange` L103, `event` L104 |
| [service/NotificationService.java](../../src/main/java/kr/ac/unilife/service/NotificationService.java#L1) | 알림 파생과 읽음 상태 처리 | `list` L22, `feed` L40, `markRead` L44, `markAllRead` L49, `saveReceipt` L53 |
| [service/OllamaClient.java](../../src/main/java/kr/ac/unilife/service/OllamaClient.java#L1) | 루프백 로컬 모델 호출·응답 검증 | `generate` L27, `validate` L51, `text` L63, `invalid` L64 |
| [service/OperationsService.java](../../src/main/java/kr/ac/unilife/service/OperationsService.java#L1) | 운영 상태와 배포 소스 열람 처리 | `allowed` L16, `status` L17 |
| [service/PlannerService.java](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L1) | 수업 시간표 CRUD와 시간 충돌 검사 처리 | `ownedCourse` L23, `ownedItem` L24, `missing` L25, `courses` L26, `course` L29, `saveCourse` L30, `deleteCourse` L38, `items` L41, `item` L44, `saveItem` L45, `deleteItem` L50 |
| [service/PreferencesService.java](../../src/main/java/kr/ac/unilife/service/PreferencesService.java#L1) | 화면 위젯과 알림 개인화 처리 | `Form` L13, `get` L16, `view` L17, `save` L18 |
| [service/RecommendationService.java](../../src/main/java/kr/ac/unilife/service/RecommendationService.java#L1) | 로컬 AI 학습 추천 처리 | `inputs` L22, `generate` L26 |
| [service/RecoveryMailer.java](../../src/main/java/kr/ac/unilife/service/RecoveryMailer.java#L1) | 선택 SMTP와 제한된 비동기 발송 | `available` L28, `enqueue` L29, `send` L33 |
| [service/RecoveryRateLimiter.java](../../src/main/java/kr/ac/unilife/service/RecoveryRateLimiter.java#L1) | 메모리 15분 복구 요청 수 제한 | `Window` L12, `check` L17, `check` L18, `limited` L25 |
| [service/RecoveryService.java](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L1) | 계정 복구 코드와 메일 링크 처리 | `Delivery` L27, `mailAvailable` L31, `hasCode` L32, `issueCode` L33, `findEmail` L41, `resetWithCode` L45, `resetWithLink` L46, `reset` L47, `requestEmail` L63, `discard` L80, `lockedUser` L83, `state` L84, `clearLink` L85, `secret` L86, `hashCode` L87, `normalize` L88, `hash` L89, `invalid` L90 |
| [service/SourceLibrary.java](../../src/main/java/kr/ac/unilife/service/SourceLibrary.java#L1) | 운영 상태와 배포 소스 열람 처리 | `SourceFile` L14, `search` L36, `find` L40, `size` L41, `allowed` L42, `mask` L59, `safeReference` L68, `language` L75 |
| [service/StudyPlanService.java](../../src/main/java/kr/ac/unilife/service/StudyPlanService.java#L1) | 학습계획 CRUD와 공강 기반 자동 분할 처리 | `Form` L13, `Generate` L14, `bad` L17, `owned` L18, `view` L19, `list` L20, `one` L21, `free` L22, `save` L27, `done` L28, `delete` L29, `generate` L30, `availability` L33, `availabilityFor` L34 |
| [service/TeamService.java](../../src/main/java/kr/ac/unilife/service/TeamService.java#L1) | 팀 생성 참가와 구성원 권한 처리 | `missing` L23, `owner` L34, `summary` L37, `list` L42, `detail` L45, `create` L55, `apply` L59, `update` L60, `join` L61, `remove` L66, `removeMember` L69, `leave` L74, `delete` L75, `task` L76, `saveTask` L79, `deleteTask` L85, `status` L86, `comment` L87, `availability` L88 |
| [service/UniversityCatalogService.java](../../src/main/java/kr/ac/unilife/service/UniversityCatalogService.java#L1) | 프로필과 소속 대학 변경 처리 | `search` L32, `search` L33, `selection` L43, `run` L48, `importOfficialJson` L77, `apply` L83, `required` L127, `catalogKey` L132, `bundledRows` L140, `blankToNull` L155 |
| [service/Views.java](../../src/main/java/kr/ac/unilife/service/Views.java#L1) | 화면 Map·상태·날짜 레이블 공통 변환 | `map` L10, `options` L16, `course` L19, `item` L23, `task` L31 |
| [weather/WeatherClient.java](../../src/main/java/kr/ac/unilife/weather/WeatherClient.java#L1) | Open-Meteo 제한 HTTP 요청·크기 검사 | `getBody` L36, `onSubscribe` L37, `onNext` L38, `onError` L43, `onComplete` L44 |
| [weather/WeatherController.java](../../src/main/java/kr/ac/unilife/weather/WeatherController.java#L1) | 학교 지역 날씨 조회 처리 | 타입·record·enum 선언 및 생성자 중심 |
| [weather/WeatherRegion.java](../../src/main/java/kr/ac/unilife/weather/WeatherRegion.java#L1) | 학교 지역과 대표 예보 좌표의 매핑 | 타입·record·enum 선언 및 생성자 중심 |
| [weather/WeatherService.java](../../src/main/java/kr/ac/unilife/weather/WeatherService.java#L1) | 학교 지역 날씨 조회 처리 | `Snapshot` L18, `view` L20, `number` L70, `value` L71, `summary` L72 |
| [web/AuthController.java](../../src/main/java/kr/ac/unilife/web/AuthController.java#L1) | 회원가입과 비밀번호 저장 처리 | `schoolOptions` L25 |
| [web/CalendarController.java](../../src/main/java/kr/ac/unilife/web/CalendarController.java#L1) | 통합 캘린더와 JSON 이벤트 피드 처리 | `rangeDate` L39 |
| [web/ChatController.java](../../src/main/java/kr/ac/unilife/web/ChatController.java#L1) | 팀 채팅 JSON 전송과 SSE 수신 처리 | `Message` L23 |
| [web/DashboardController.java](../../src/main/java/kr/ac/unilife/web/DashboardController.java#L1) | 통합 대시보드 처리 | `kind` L39 |
| [web/EnhancementController.java](../../src/main/java/kr/ac/unilife/web/EnhancementController.java#L1) | 학습계획 CRUD와 공강 기반 자동 분할 처리 | `StatusForm` L26, `Comment` L27, `parseDate` L32 |
| [web/ErrorAdvice.java](../../src/main/java/kr/ac/unilife/web/ErrorAdvice.java#L1) | 예외를 상태와 오류 HTML로 변환 | 타입·record·enum 선언 및 생성자 중심 |
| [web/Forms.java](../../src/main/java/kr/ac/unilife/web/Forms.java#L1) | HTTP 입력 record DTO와 Validation 제약 | `Register` L11, `Profile` L16, `CourseForm` L20, `ItemForm` L24, `TeamForm` L27, `TaskForm` L30, `Join` L33 |
| [web/NotificationController.java](../../src/main/java/kr/ac/unilife/web/NotificationController.java#L1) | HTTP 요청·View 또는 JSON 연결 | `Read` L16 |
| [web/PlannerController.java](../../src/main/java/kr/ac/unilife/web/PlannerController.java#L1) | 수업 시간표 CRUD와 시간 충돌 검사 처리 | `days` L25, `courseForm` L30, `itemForm` L54, `itemRedirect` L61 |
| [web/RecommendationController.java](../../src/main/java/kr/ac/unilife/web/RecommendationController.java#L1) | HTTP 요청·View 또는 JSON 연결 | `prepare` L15 |
| [web/RecoveryController.java](../../src/main/java/kr/ac/unilife/web/RecoveryController.java#L1) | HTTP 요청·View 또는 JSON 연결 | `CurrentPassword` L18, `Code` L19, `Email` L20, `Reset` L23, `CodeReset` L24, `signedOut` L37 |
| [web/SourceController.java](../../src/main/java/kr/ac/unilife/web/SourceController.java#L1) | 운영 상태와 배포 소스 열람 처리 | `encode` L29 |
| [web/TeamController.java](../../src/main/java/kr/ac/unilife/web/TeamController.java#L1) | 팀 생성 참가와 구성원 권한 처리 | `taskForm` L37, `redirect` L47 |
| [web/UniversityCatalogController.java](../../src/main/java/kr/ac/unilife/web/UniversityCatalogController.java#L1) | 대학 검색과 카탈로그 관리 처리 | 타입·record·enum 선언 및 생성자 중심 |
| [web/ViewAdvice.java](../../src/main/java/kr/ac/unilife/web/ViewAdvice.java#L1) | 공통 CSRF·로그인·알림·운영 메뉴 Model 구성 | 타입·record·enum 선언 및 생성자 중심 |

## 프론트 리소스와 테스트 전수 색인

화면별 템플릿 및 모든 자체 JavaScript·CSS 경로는 [6번 프론트 학습](06_FRONTEND_STUDY_GUIDE.md)에 있다. 테스트 표는 코드 존재와 검증 의도를 설명하며 현재 재실행 여부와 구분한다.

| 실제 Java 테스트 파일 32개 | 테스트 함수 색인 |
| --- | --- |
| [AccountRecoveryTest.java](../../src/test/java/kr/ac/unilife/AccountRecoveryTest.java#L1) | publicRecoveryPagesAndLinksAreAvailable, codeRequiresCurrentPasswordAndCsrfAndOnlyHashIsStored, emailLookupNeedsValidCodeAndDoesNotConsumeIt, regenerationInvalidatesOldCode, codeResetChangesLoginConsumesCodeAndInvalidatesExistingSession, invalidPasswordDoesNotConsumeCode, absentSmtpIsExplicitAndNeverRevealsAnAccount, concurrentUseOfSameCodeAllowsExactlyOneReset, resetAlsoClosesAnAlreadyOpenChatStream, passwordVerifiedBeforeResetCannotReceiveNewSessionVersion |
| [CalendarFeedEndpointTest.java](../../src/test/java/kr/ac/unilife/CalendarFeedEndpointTest.java#L1) | authenticatedCalendarFeedRejectsInvalidOrExcessiveRanges |
| [CalendarFeedSecurityTest.java](../../src/test/java/kr/ac/unilife/CalendarFeedSecurityTest.java#L1) | feedKeepsPrivateOwnershipMembershipAndDistinctSameTitleEvents, anonymousFeedIsProtectedAndMutationIsNotExposed, calendarStylesHaveFreshNonceAndScriptPolicyRemainsStrict, dateClickPrefillsExistingFormWithoutAllowingInvalidDate, lateAnonymousFaviconNeverCreatesOrReplacesALoginSession |
| [CommittedFlowTest.java](../../src/test/java/kr/ac/unilife/CommittedFlowTest.java#L1) | independentHttpRequestsCommitAndRenderWithoutAnOpenPersistenceContext, concurrentMemberRemovalAndAssignmentCannotLeaveDepartedAssignee |
| [DemoSeedTest.java](../../src/test/java/kr/ac/unilife/DemoSeedTest.java#L1) | demoProfileCreatesTwoUsersAndUsableRelatedSamples |
| [EnhancementTest.java](../../src/test/java/kr/ac/unilife/EnhancementTest.java#L1) | newPagesAreAuthenticatedAndRenderWithEmptyState, studySessionsValidateConflictsOwnershipAndCsrf, automaticPlanSplitsAndIsAtomicAndPreservesSessionsOnItemDeletion, preferencesPersistPerAccountAndLeadDaysDriveNotifications, teamBoardCommentsAndStatusRequireMembership, notificationFiltersRejectInvalidAndShowOnlyChosenTypes, operationsIsExplicitAllowlistOnly, insufficientAutomaticWindowRollsBackAllParts, studyCalendarUsesKstAndDoesNotLeakToAnotherAccount, concurrentStudyWritesCannotDoubleBook |
| [IntegratedCalendarTest.java](../../src/test/java/kr/ac/unilife/IntegratedCalendarTest.java#L1) | expandsWeeklyCoursesOnlyInsideMonthAndFiltersPersonalItems, officialInclusiveDateRangeSpansYearBoundaryAndRetainsSource, teamCalendarUsesCurrentMembershipForProjectsAndTasks, unsupportedSchoolPreservesPersonalFallbackAndFiltersAreBounded, rejectsMalformedUnboundedMonthsAndUnknownFilters, fullCalendarUsesExclusiveEndForAcademicPeriodAndKstForTimedItems |
| [LateFeaturesTest.java](../../src/test/java/kr/ac/unilife/LateFeaturesTest.java#L1) | deadlineNotificationsBelongToOwnerAndReadIsIdempotent, completedAndDistantItemsDoNotNotifyButAssignedTasksDo, chatPersistsTextAndOnlyCurrentTeamMembersCanReadOrSend, chatRejectsBlankOversizedAndMissingCsrfAndCleansUpWithTeam, chatHistoryCursorSeparatesNewMessagesAndRejectsInvalidCursors, sseRequiresMembershipAndStopsAfterLogout, recommendationsPageRequiresLoginAndWorksWithoutAnyExternalKey, completedEmitterDuringRevocationCannotEscapePollingBoundary |
| [PlatformIntegrationTest.java](../../src/test/java/kr/ac/unilife/PlatformIntegrationTest.java#L1) | passwordsAreHashedAndRealSessionLoginWorks, duplicateEmailIsNormalizedAndRejected, invalidRegistrationAndCsrfAreRejected, profileUpdatesOnlyCurrentUser, courseCrudAndWeeklyTimetableRender, invalidCourseTimesAndOverlapAreRejected, courseOwnershipAndLinkedItemSurviveCourseDeletion, allItemKindsCreateUpdateDeleteAndFilter, itemOwnershipAndForeignCourseAreEnforced, malformedItemInputReturns400WithoutWrites, dashboardEscapesUserContentAndDoesNotLeakOtherUsers, teamCreationJoinAndDuplicateJoinAreIdempotent, outsiderCannotReadOrMutateTeam, onlyOwnerCanManageTeamAndRemoveMembers, taskCrudRejectsNonMemberAssigneeAndHandlesRemoval, tasksCannotBeMovedAcrossTeamUrlsAndTeamDeletionCascades, memberCanLeaveButOwnerCannotOrphanTeam, everyScreenRendersForNewUser |
| [PublicProfileTest.java](../../src/test/java/kr/ac/unilife/PublicProfileTest.java#L1) | localTunnelHeadersSetSecureCookieAndSeparatePublicClientLimits |
| [RecommendationBoundaryTest.java](../../src/test/java/kr/ac/unilife/RecommendationBoundaryTest.java#L1) | modelReceivesOnlyOwnedMinimalDataAndOutputIsEscaped, unknownModelItemIdsCannotBecomeLinks, malformedModelOutputIsAnExplicitError, localModelFailureDoesNotFallbackToAnotherProvider, outgoingSchemaConstrainsReferencesAndStudyDuration |
| [RecoveryMailTest.java](../../src/test/java/kr/ac/unilife/RecoveryMailTest.java#L1) | actualSmtpCarriesHashedTenMinuteSingleUseResetLink, replacementAndExpiryInvalidateLinks, unknownAndKnownEmailsHaveSameResponseAndUnknownDoesNotSend, failedSmtpInvalidatesUnsentLinkAndPreservesPassword |
| [RecoveryRateLimiterTest.java](../../src/test/java/kr/ac/unilife/RecoveryRateLimiterTest.java#L1) | publicRecoveryIsLimitedPerKeyAndWindowExpires |
| [SourceViewerTest.java](../../src/test/java/kr/ac/unilife/SourceViewerTest.java#L1) | anonymousSourceRequiresLogin, sourceHtmlIsEscapedAndOnlyListedFilesAreReadable, navigationAndSearchAreConnectedWithoutRunningSource |
| [StartupTest.java](../../src/test/java/kr/ac/unilife/StartupTest.java#L1) | loginPageIsPublicAndRendered |
| [UiPresentationTest.java](../../src/test/java/kr/ac/unilife/UiPresentationTest.java#L1) | themeBackgroundsLoadBeforeLoginWhilePrivatePagesStayProtected, completionUsesExistingEndpointWithoutLosingTitleNotesPriorityOrCourse, mainWeekIsMondayToFridayAndExistingWeekendClassesRemainAvailable, authRecoveryAndSettingsScreensHaveThemeControlsAndExistingRoutes |
| [UniversityCatalogTest.java](../../src/test/java/kr/ac/unilife/UniversityCatalogTest.java#L1) | officialNationalSnapshotContains442DistinctSchoolsAndStableKeys, publicSearchIsBoundedAndSeparatesCampus, registrationSupportsOldConstructorAndRejectsUnknownUniversity, changingSchoolPreservesPersonalItemsAndTeams |
| [ViewsTest.java](../../src/test/java/kr/ac/unilife/ViewsTest.java#L1) | soonIncludesExactThreeDayBoundaryButExcludesLaterItems, overdueUsesConfiguredTimezoneAndExcludesCompletedItems, emptyAssigneeDisplaysUnassignedAndSelectionMatchesExistingStatus |
| [CalendarSyncTest.java](../../src/test/java/kr/ac/unilife/calendar/CalendarSyncTest.java#L1) | cachesSameSchoolAndUpdatesMovedDatesWithoutDuplicates, emptyOrFailedFetchPreservesLastGoodEvents, malformedDuplicatesRollBackAndRecordFailure, universityScopeAndSharedCacheAreIndependentOfUser, removingEarlierRepeatedTitleCannotOverwriteOrDuplicateLaterEvent, nextAcademicYearDoesNotCollideWithPreviousRepeatedTitles, legacyIdentityUpgradesWithoutDuplicateAndMovedDateUpdates, legacyPartialYearBackfillRequiresUnchangedRepeatedOccurrences, repeatedTitleRemovalWithinSourceYearStillFails, unmappedLegacySourceIdentityPreservesPreviousCache, concurrentSyncRunsOneFetch, historySkipsInitialTracksUpdatesAndAdditionsAndSurvivesFailure |
| [KoreaCalendarProviderTest.java](../../src/test/java/kr/ac/unilife/calendar/KoreaCalendarProviderTest.java#L1) | selectsCategoryFromOfficialYearOptionsRatherThanAssumingCurrentId, realSemestersPreserveRangesAndNextYearFebruaryWithoutAugustDuplicates, annualFetchUsesPublishedYearSelectorAndCachesCompleteDisjointCohorts, changedColumnsMonthCarryEmptyOrWrongSelectionFailClosed, sharedClientAllowsOnlyFixedNumericCalendarQueries |
| [OfficialCalendarProviderTest.java](../../src/test/java/kr/ac/unilife/calendar/OfficialCalendarProviderTest.java#L1) | annualFetchCachesWholeAcademicYearsIncludingNextJanuaryAndFebruary, dongyangRealAcademicYearUsesFullDatesAndCrossYearWinterBreak, dongyangRejectsMissingPairsEmptyYearAndVisibleDateDrift, movedDateKeepsStableExternalKey, yonseiRealCalendarDeduplicatesOverlappingMonthListsAndInfersNextMonth, namedRobotGroupOverridesWildcardAndSourceUrlsAreFixed, robotsHonorsExplicitProhibitionsAndAllowExceptions |
| [SnuCalendarProviderTest.java](../../src/test/java/kr/ac/unilife/calendar/SnuCalendarProviderTest.java#L1) | officialYearHasFullRangesAndFollowingJanuaryFebruary, previousAcademicYearIsIndependentAndDateMovementKeepsIdentity, unknownYearMissingMonthsOrChangedRowsFailClosed, silentlyChangedMonthRowClassesCannotProducePartialSuccess, sourcePolicyAllowsThisCollectorAndSourceQueryIsRestricted |
| [HolidayCacheWriterTest.java](../../src/test/java/kr/ac/unilife/holiday/HolidayCacheWriterTest.java#L1) | replacesAnnualSnapshotWithoutOverwritingOtherSourceOrYear |
| [HolidayServiceTest.java](../../src/test/java/kr/ac/unilife/holiday/HolidayServiceTest.java#L1) | noKeyIsBlockedAndQueriesNeverFetchOrWrite, combinesDuplicateDateAndTitleButRetainsDifferentTitles, failureNeverReplacesOldYearAndReadsCachedOfficialData, explicitMockUsesSeparateSourceAndLabelsEveryEvent, incorrectlyTaggedMockCannotAppearAsOfficial, yearAndDateRangeBoundariesAreValidated, duplicatedProviderRowsCannotReplacePreviouslyGoodCache |
| [HolidaySyncLifecycleTest.java](../../src/test/java/kr/ac/unilife/holiday/HolidaySyncLifecycleTest.java#L1) | optionalStartupAndDailySyncCurrentAndNextKoreanYear |
| [KasiHolidayClientTest.java](../../src/test/java/kr/ac/unilife/holiday/KasiHolidayClientTest.java#L1) | parsesOfficialXmlAndJsonFormats, rejectsXxeErrorsWrongYearsOversizeAndIncompleteMetadata, fetchesAllThreeKindsAndRejectsPartialPagination, collectsEveryPageAndRejectsChangingYearTotals, rejectsSameKindDuplicateIdentityWithinAndAcrossPages, noKeyCanNeverConstructRequestAndErrorsContainNoSecret |
| [SourceLibraryTest.java](../../src/test/java/kr/ac/unilife/service/SourceLibraryTest.java#L1) | deployedSnapshotContainsRealApplicationAndViewerSources, privateRuntimeAndTraversalPathsAreNeverInSourceList, literalCredentialsAreMaskedWhileEnvironmentNamesRemainReadable, environmentPlaceholderCannotHideLiteralFallbackOrSuffix |
| [UniversityCatalogCsvTest.java](../../src/test/java/kr/ac/unilife/service/UniversityCatalogCsvTest.java#L1) | readsQuotedCommasEscapesNewlinesAndEmptyColumns, rejectsMalformedQuotedCatalog |
| [UniversityCatalogRefreshTest.java](../../src/test/java/kr/ac/unilife/service/UniversityCatalogRefreshTest.java#L1) | publicSearchIncludesValidatedFilterAndType, filtersOfficialTypeAndRegionWithoutChangingExistingSearch, bootstrapPreservesExistingIdsDetailsAndCalendarStatus, completeOfficialRefreshPreservesIdsAndProviderState, incompleteMalformedAndDuplicateRefreshNeverMutatesCache |
| [UniversityWebsiteTest.java](../../src/test/java/kr/ac/unilife/service/UniversityWebsiteTest.java#L1) | officialLinkRequiresHttpsHostAndNoCredentials |
| [WeatherPageTest.java](../../src/test/java/kr/ac/unilife/weather/WeatherPageTest.java#L1) | selectedSchoolWorksAcrossRealClosedTransactionAndReusesRegionCache |
| [WeatherTest.java](../../src/test/java/kr/ac/unilife/weather/WeatherTest.java#L1) | rendersSevenDaysUsingSeoulDateAndCachesByRegion, preservesMissingFieldsRatherThanInventingZero, retainsLastGoodForecastAndBacksOffFailures, initialFailureIsUnavailableAndSeparateRegionsNeverLeakForecasts, unconfiguredAndUnsupportedSchoolsDoNotUseNetwork, rejectsWrongTimezoneAndEmptyForecastWithoutReplacingLastGood, mapsAllSeventeenProvinceNamesAndAliases |


## 3레이어 구조 점검 및 로컬 수정 (2026-12-02)

Campus는 논리적으로 표현(Controller), 업무(Service), 영속(Repository/JPA) 계층으로 구성한다. 이것은 물리 서버 3대의 3티어 배포를 뜻하지 않는다. Entity는 저장할 도메인 모델이며 별도의 네 번째 처리 단계라고 설명할 필요는 없다. 인증은 Controller 앞의 Security 필터에서 처리할 수 있다.

대시보드가 TaskRepository와 MemberRepository를 직접 호출하던 예외를 확인하여 `TeamService.dashboardTasks(email,today)`로 이동했다. Controller는 Service 결과를 `briefTeam` Model에 넣는다. 조회 조건(본인에게 배정, 오늘 또는 지난 마감, 미완료, 현재 팀 소속), 정렬과 title/url 필드는 유지한다. 새 Service 메서드에는 읽기 전용 트랜잭션을 명시했다.

```mermaid
flowchart LR
 B[브라우저] --> C[표현 계층: DashboardController]
 C --> S[업무 계층: TeamService.dashboardTasks]
 S --> T[영속 계층: TaskRepository]
 S --> M[영속 계층: MemberRepository]
 T --> DB[(H2)]
 M --> DB
```

근거: [DashboardController.java L29](../../src/main/java/kr/ac/unilife/web/DashboardController.java), [TeamService.java L90](../../src/main/java/kr/ac/unilife/service/TeamService.java). 회귀 검증: [DashboardLayeringTest](../../src/test/java/kr/ac/unilife/DashboardLayeringTest.java)는 마감·완료·현재 팀 소속 조건과 모든 웹 Controller의 Repository 필드 의존 부재를 검사한다. 이 검사는 계층 설계 전체를 형식적으로 증명하거나 운영 E2E를 대신하지 않는다.

**배포 상태:** 변경은 운영 서버에도 배포했다. DB Entity 변경은 없으며 세션·JWT 로그인 검증을 완료했다. 발표 시 이 차이를 구분한다. 기존의 '소스 변경 없음' 기록은 이전 읽기 전용 분석 단계에 대한 기록이며 이번 승인된 수정에는 적용하지 않는다.

**최승주:** “Controller는 HTTP 입력과 응답, Service는 업무 규칙, Repository는 DB 접근을 담당합니다. 대시보드의 직접 Repository 호출을 Service로 옮겨 이 경계를 정리했습니다. 기존 결과와 권한 조건은 유지했고 운영에도 배포하고 공개 HTTPS 인증을 검증했습니다.”

**서태웅:** “화면과 요청 형식은 같고 Controller가 Model을 만들어 Mustache에 전달합니다. 3레이어는 코드 책임 분리이며 서버를 세 대 운영한다는 뜻은 아닙니다.”


## JWT API 추가 보완 (2026-12-02, 로컬 구현·운영 적용 완료)

사용자 선택에 따라 **기존 세션 로그인 유지 + JWT API 추가**로 구현했다. 서버 렌더링 화면·폼·SSE는 기존 JSESSIONID 세션을 사용하며 UI 로그인 버튼을 JWT로 전환하지 않았다. 소셜 로그인이나 OAuth 인가 서버를 추가한 것은 아니다.

| HTTP | 경로 | 요청 | 응답 | 인증 |
|---|---|---|---|---|
| POST | /api/auth/login | application/json의 email, password | accessToken, tokenType=Bearer, expiresIn=900 | 비밀번호 검증 |
| GET | /api/auth/me | Authorization: Bearer <발급받은 토큰> | email, authentication=JWT | JWT 필수 |
| POST | /api/auth/logout | Authorization: Bearer <발급받은 토큰> | 204 | JWT 필수 |

API 전용 경로와 Authorization 헤더가 있는 /api/** 요청에는 우선순위 1의 stateless Security 체인을 적용한다. JWT 전용 경로는 기존 세션 쿠키가 있어도 인증하지 않는다. 잘못된 토큰에서 세션 인증으로 우회하지 않는다. Authorization 헤더가 없는 기존 /api/** 요청은 기존 화면 세션 정책을 유지한다. /profile, /items와 /teams 등의 화면·SSE는 Bearer JWT 대상으로 추가하지 않았다.

```mermaid
sequenceDiagram
 participant C as API 클라이언트
 participant W as TokenAuthController
 participant S as JwtLoginService
 participant A as DaoAuthenticationProvider
 participant DB as UserRepository / H2
 C->>W: POST /api/auth/login (JSON)
 W->>S: login(email,password,address)
 S->>A: 인증 요청
 A->>DB: 이메일로 사용자 조회
 A-->>S: BCrypt 검증 후 AccountPrincipal
 S-->>C: RS256 JWT (15분)
 C->>S: 별도 Security 체인을 통한 Bearer API 요청
 S->>DB: 계정 자격 버전 확인
 S-->>C: 검증 후 API 응답
```

서명은 Spring Security/Nimbus의 RS256을 사용한다. issuer=campus, audience=campus-api, 만료·not-before·issued-at, 토큰 ID, 계정 자격 버전과 폐기 여부를 확인한다. 일반 서명 JWT는 암호화가 아니므로 비밀번호나 비밀값을 payload에 넣지 않는다. 발급 응답은 no-store이다. 로그인은 원격 주소별 15분에 30회로 제한한다. 프록시 환경에서 실제 클라이언트 주소를 신뢰하는 정책은 배포 환경에서 따로 검토해야 하며 임의 X-Forwarded-For 값을 인증 근거로 쓰지 않는다.

로그아웃은 해당 JWT ID를 만료까지 메모리 폐기 목록에 보관한다. 다른 JWT나 기존 화면 세션을 일괄 로그아웃시키지 않는다. 비밀번호 변경은 DB credentialVersion을 바꾸므로 다음 JWT API 요청에서 기존 토큰을 거절한다. **JWT 검증도 계정 버전 확인 때문에 DB를 조회한다.**

키는 프로세스 시작 시 메모리에서 생성하며 파일·문서에 저장하지 않는다. 재시작하면 이전 JWT는 서명이 맞지 않아 무효가 된다. 다중 서버 키 공유나 지속 키 관리, 갱신 토큰은 현재 구현하지 않았다. 액세스 토큰 만료 후 다시 로그인한다. 폐기 목록과 로그인 제한 목록에는 크기 제한이 있다. 이 방식은 단일 프로세스 로컬 구현 범위이며 운영 배포 완료나 분산 인증 완성을 뜻하지 않는다.

브라우저용 기존 체인은 CSRF를 유지한다. Bearer API 체인은 쿠키 인증을 사용하지 않으므로 그 체인에 한해 CSRF를 비활성화한다. JWT를 쿠키로 자동 전송하도록 바꾸면 이 전제를 다시 검토해야 한다. 클라이언트의 토큰 보관 UI는 추가하지 않았다.

소스 근거:
- [TokenAuthController](../../src/main/java/kr/ac/unilife/web/TokenAuthController.java): JSON 검증, 로그인 응답, me, logout.
- [JwtLoginService](../../src/main/java/kr/ac/unilife/service/JwtLoginService.java): 인증 위임, 발급·검증·폐기·요청 제한.
- [JwtApiSecurityConfig](../../src/main/java/kr/ac/unilife/config/JwtApiSecurityConfig.java): 체인 선택, stateless, Bearer 검증. 기존 SecurityConfig는 화면 로그인을 유지한다.
- [JwtApiTest](../../src/test/java/kr/ac/unilife/JwtApiTest.java), [JwtLifetimeTest](../../src/test/java/kr/ac/unilife/JwtLifetimeTest.java): 발급·변조·로그아웃·자격 버전·만료·재시작·세션 호환 검사.

**교수님 질문: 결국 JWT를 사용하나요?** 기존 운영 화면은 세션 방식입니다. API 클라이언트를 위한 별도 JWT 로그인을 운영에도 배포했습니다. 운영에도 배포하고 공개 HTTPS 인증을 검증했습니다.

**교수님 질문: 왜 두 가지 방식을 유지하나요?** 기존 Mustache 화면과 SSE의 인증 계약을 유지하면서 API 클라이언트의 Bearer 인증을 분리하기 위해서입니다. 이는 이번 사용자 요청에 따른 변경 이유이며 최초 세션 선택 당시의 팀 의사결정 기록과는 구분합니다.

**최승주 대본:** “기존 웹 화면에는 세션을 유지하고 JWT 전용 API를 추가했습니다. 로그인 API가 JSON을 받고 BCrypt 인증 뒤 RS256 토큰을 발급합니다. 15분 만료와 폐기 목록, 계정 자격 버전을 검사합니다. 키와 폐기 상태는 프로세스 메모리에 있으며 운영에도 적용하고 공개 HTTPS 인증을 검증했습니다.”

**서태웅 대본:** “기존 화면은 폼과 JSESSIONID를 그대로 사용합니다. 새 JWT는 API 응답으로만 전달하고 클라이언트가 Authorization 헤더에 넣습니다. 현재 화면에 JWT 저장이나 자동 갱신 UI를 넣지는 않았습니다. 쿠키 전송 방식과 JWT 토큰 형식을 구분하겠습니다.”

일반 원리 참고: [Spring Security 6.5 JWT Resource Server](https://docs.spring.io/spring-security/reference/6.5/servlet/oauth2/resource-server/jwt.html). 라이브러리 원리를 확인하는 자료이며 Campus 동작의 근거는 실제 소스와 테스트이다.


## 최신 운영 확인 (2026-12-02 KST)

운영 배포 및 공개 HTTPS 세션·JWT 인증 검증을 완료했다. 이전의 로컬 단계 검증 기록 이후 **전체 격리 테스트 161개**를 실행하여 모두 통과했다. 구체적인 응답 상태, 백업 및 미검증 범위는 [운영 인증 검증 결과](PRODUCTION_AUTH_VERIFICATION.md)를 기준으로 설명한다. 초기 선택 테스트 43개 기록은 당시 범위이며 전체 테스트 수를 뜻하지 않는다.
