> **2026-12-02 운영 배포·검증 기준:** 기존 화면의 폼·세션 로그인은 유지하고 별도 JWT API를 추가했다. JWT API와 대시보드 계층 분리 변경은 운영에 배포하여 공개 HTTPS 인증 검증까지 완료했다. 기존 74개 경로는 운영 분석 기준이고 운영도 JWT 3개를 추가한 77개이다. 아래 기존 구현 설명과 구분하며 마지막 보완 절을 함께 읽는다.

# Campus 실제 데이터베이스 설계와 CRUD

분석 기준: 2026년 12월 1일 · Campus 0.1.0 · Java 21 · Spring Boot 3.5.16.

실제 프로젝트: `/Users/a1/Projects/university-life-platform`. 실행 JAR SHA-256: `72afc39bd13a9a7a797e5541776008759de5836e00731322f90934263bcf36a9`. 실행 PID 68050와 JAR 내 소스·로컬 파일 221개의 일치를 확인했다. Git 브랜치는 `codex/university-mvp`이며 커밋이 없어 커밋 번호 대신 JAR 해시를 사용한다.

이 자료는 코드와 별도 읽기 전용 DB 스냅샷에 근거한 설명이다. **구현 방식의 효과를 설명한 ‘해석’은 작성자의 실제 선택 동기를 확인한 진술이 아니다.** 운영 데이터를 바꾸는 요청·배치·복구·메일·AI 호출은 실행하지 않았다. 변경한 프로젝트 파일은 이 `docs/presentation` 산출물뿐이다.

## DB를 읽는 기초

테이블은 같은 속성 집합의 행을 저장한다. PK는 행 식별자, FK는 참조 존재 검사, UNIQUE는 중복 값 또는 조합 방지, NOT NULL은 필수 값이다. 인덱스는 조회 경로를 돕는 구조이며 업무 조건을 모두 검증하는 장치는 아니다. ORM은 객체와 테이블 사이 매핑이고 SQL DB를 대체하는 별도 저장소가 아니다.

## 실제 구성과 확인 범위

H2 2.3.232의 파일 DB이며 사용자 스키마는 PUBLIC 하나, 애플리케이션 테이블 18개·컬럼 134개·PK 18개·FK 20개·UNIQUE 10개·인덱스 55개·명시 CHECK 0개이다. INFORMATION_SCHEMA 시스템 테이블은 집계에서 제외했다. 현재 운영 파일의 별도 복사본에서 읽기 전용 메타데이터를 다시 조회했고 이전 스키마와 구조가 같았다. 복사 중 트랜잭션 일관성을 보증하는 DB 백업 API를 사용한 것은 아니다. 운영 데이터 행은 문서에 포함하지 않는다.

[application.properties 4행](../../src/main/resources/application.properties#L4) / [application.properties 7행](../../src/main/resources/application.properties#L7)

파일 JDBC URL, JPA·Hibernate `ddl-auto=update`, `open-in-view=false` 구성이다. Flyway/Liquibase 마이그레이션이 존재한다고 설명하지 않는다. SQL 정본은 [데이터 없는 스키마](assets/DATABASE_SCHEMA.sql)이다.

## 전체 ERD

실선은 실제 DB FK이고 점선은 코드의 논리적 연결이다. PK·FK·UK를 컬럼 옆에 표시한다. 원은 선택 0, 막대는 1, 갈퀴는 다수를 뜻한다. `TIMESTAMP_TZ_6_` 같은 Mermaid 타입 표기는 문법을 위한 이름이며 실제 자료형은 상세 표와 SQL에 정확히 적었다.

```mermaid
erDiagram
    ACADEMIC_CHANGE {
        BIGINT ID PK
        VARCHAR_4000_ AFTER_TEXT
        VARCHAR_4000_ BEFORE_TEXT
        TIMESTAMP_TZ_6_ CHANGED_AT
        BIGINT EVENT_ID
        VARCHAR_20_ KIND
        VARCHAR_500_ SOURCE_URL
        VARCHAR_500_ TITLE
        BIGINT UNIVERSITY_ID
    }
    ACADEMIC_EVENT {
        BIGINT ID PK
        BOOLEAN ALL_DAY
        VARCHAR_30_ CATEGORY
        VARCHAR_64_ CONTENT_HASH
        VARCHAR_2000_ DESCRIPTION
        DATE END_DATE
        TIME_6_ END_TIME
        VARCHAR_100_ EXTERNAL_KEY
        TIMESTAMP_TZ_6_ LAST_SEEN_AT
        VARCHAR_500_ SOURCE_URL
        DATE START_DATE
        TIME_6_ START_TIME
        VARCHAR_30_ STATUS
        VARCHAR_500_ TITLE
        TIMESTAMP_TZ_6_ UPDATED_AT
        BIGINT SOURCE_ID FK
        BIGINT UNIVERSITY_ID FK
    }
    ACCOUNT_RECOVERY {
        BIGINT ID PK
        VARCHAR_64_ RECOVERY_CODE_HASH UK
        TIMESTAMP_TZ_6_ RESET_EXPIRES_AT
        VARCHAR_64_ RESET_TOKEN_HASH UK
        BIGINT USER_ID FK,UK
    }
    APP_USER {
        BIGINT ID PK
        VARCHAR_254_ EMAIL UK
        VARCHAR_50_ NAME
        VARCHAR_100_ PASSWORD_HASH
        BIGINT CREDENTIAL_VERSION
        BIGINT UNIVERSITY_ID FK
    }
    CALENDAR_SYNC_RUN {
        BIGINT ID PK
        INTEGER CREATED_COUNT
        VARCHAR_300_ ERROR_SUMMARY
        INTEGER FETCHED_COUNT
        TIMESTAMP_TZ_6_ FINISHED_AT
        TIMESTAMP_TZ_6_ STARTED_AT
        VARCHAR_30_ STATUS
        INTEGER UPDATED_COUNT
        BIGINT SOURCE_ID FK
    }
    CHAT_MESSAGE {
        BIGINT ID PK
        VARCHAR_2000_ BODY
        TIMESTAMP_6_ SENT_AT
        BIGINT SENDER_ID FK
        BIGINT TEAM_ID FK
    }
    COURSE {
        BIGINT ID PK
        INTEGER DAY_OF_WEEK
        TIME_6_ ENDS_AT
        VARCHAR_120_ LOCATION
        TIME_6_ STARTS_AT
        VARCHAR_120_ TITLE
        BIGINT OWNER_ID FK
    }
    HOLIDAY_YEAR_CACHE {
        VARCHAR_20_ ID PK
        INTEGER CACHE_YEAR
        CLOB EVENTS_JSON
        TIMESTAMP_TZ_6_ FETCHED_AT
        VARCHAR_10_ SOURCE
    }
    NOTIFICATION_RECEIPT {
        BIGINT ID PK
        VARCHAR_180_ EVENT_KEY
        BIGINT USER_ID FK
    }
    STUDY_SESSION {
        BIGINT ID PK
        BOOLEAN DONE
        TIMESTAMP_6_ ENDS_AT
        TIMESTAMP_6_ STARTS_AT
        VARCHAR_120_ TITLE
        BIGINT ITEM_ID FK
        BIGINT OWNER_ID FK
    }
    TEAM {
        BIGINT ID PK
        DATE DEADLINE
        VARCHAR_2000_ DESCRIPTION
        VARCHAR_32_ INVITE_CODE UK
        VARCHAR_120_ NAME
        BIGINT OWNER_ID FK
    }
    TEAM_ACTIVITY {
        BIGINT ID PK
        VARCHAR_50_ ACTOR
        VARCHAR_2000_ BODY
        TIMESTAMP_TZ_6_ CREATED_AT
        VARCHAR_20_ KIND
        BIGINT TASK_ID
        VARCHAR_120_ TASK_TITLE
        BIGINT TEAM_ID FK
    }
    TEAM_MEMBER {
        BIGINT ID PK
        BIGINT TEAM_ID FK
        BIGINT USER_ID FK
    }
    TEAM_TASK {
        BIGINT ID PK
        DATE DUE_DATE
        ENUM PRIORITY
        ENUM STATUS
        VARCHAR_120_ TITLE
        BIGINT ASSIGNEE_ID FK
        BIGINT TEAM_ID FK
    }
    UNIVERSITY {
        BIGINT ID PK
        VARCHAR_1000_ CALENDAR_SOURCE_URL
        VARCHAR_20_ CALENDAR_SUPPORT_STATUS
        VARCHAR_150_ CAMPUS_NAME
        VARCHAR_150_ CATALOG_KEY UK
        TIMESTAMP_TZ_6_ CREATED_AT
        VARCHAR_200_ NAME
        VARCHAR_100_ OFFICIAL_CODE
        VARCHAR_1000_ OFFICIAL_WEBSITE
        VARCHAR_100_ REGION
        TIMESTAMP_TZ_6_ UPDATED_AT
        VARCHAR_10_ SCHOOL_TYPE
    }
    UNIVERSITY_CALENDAR_SOURCE {
        BIGINT ID PK
        BOOLEAN ENABLED
        TIMESTAMP_TZ_6_ LAST_ATTEMPT_AT
        TIMESTAMP_TZ_6_ LAST_SUCCESSFUL_SYNC_AT
        VARCHAR_30_ PROVIDER_TYPE
        VARCHAR_100_ SOURCE_IDENTIFIER
        VARCHAR_500_ SOURCE_URL
        VARCHAR_30_ SYNC_STATUS
        BIGINT UNIVERSITY_ID FK
    }
    USER_PREFERENCES {
        BIGINT ID PK
        BOOLEAN ACADEMIC_NOTICES
        BOOLEAN DEADLINE_NOTICES
        INTEGER LEAD_DAYS
        BOOLEAN STUDY_NOTICES
        BOOLEAN TEAM_NOTICES
        VARCHAR_160_ WIDGETS
    }
    WORK_ITEM {
        BIGINT ID PK
        TIMESTAMP_6_ DUE_AT
        ENUM KIND
        VARCHAR_2000_ NOTES
        ENUM PRIORITY
        ENUM STATUS
        VARCHAR_120_ TITLE
        BIGINT COURSE_ID FK
        BIGINT OWNER_ID FK
    }
    TEAM ||--o{ TEAM_TASK : "FK TEAM_ID"
    APP_USER ||--o{ TEAM_MEMBER : "FK USER_ID"
    UNIVERSITY o|--o{ APP_USER : "FK UNIVERSITY_ID"
    TEAM ||--o{ TEAM_MEMBER : "FK TEAM_ID"
    TEAM ||--o{ CHAT_MESSAGE : "FK TEAM_ID"
    WORK_ITEM o|--o{ STUDY_SESSION : "FK ITEM_ID"
    APP_USER o|--o{ TEAM_TASK : "FK ASSIGNEE_ID"
    UNIVERSITY_CALENDAR_SOURCE ||--o{ CALENDAR_SYNC_RUN : "FK SOURCE_ID"
    APP_USER ||--o{ STUDY_SESSION : "FK OWNER_ID"
    TEAM ||--o{ TEAM_ACTIVITY : "FK TEAM_ID"
    COURSE o|--o{ WORK_ITEM : "FK COURSE_ID"
    APP_USER ||--o{ TEAM : "FK OWNER_ID"
    UNIVERSITY ||--o{ UNIVERSITY_CALENDAR_SOURCE : "FK UNIVERSITY_ID"
    APP_USER ||--o{ WORK_ITEM : "FK OWNER_ID"
    APP_USER ||--o| ACCOUNT_RECOVERY : "FK USER_ID"
    APP_USER ||--o{ COURSE : "FK OWNER_ID"
    UNIVERSITY_CALENDAR_SOURCE ||--o{ ACADEMIC_EVENT : "FK SOURCE_ID"
    APP_USER ||--o{ CHAT_MESSAGE : "FK SENDER_ID"
    APP_USER ||--o{ NOTIFICATION_RECEIPT : "FK USER_ID"
    UNIVERSITY ||--o{ ACADEMIC_EVENT : "FK UNIVERSITY_ID"
    APP_USER ||..o| USER_PREFERENCES : "LOGICAL ID"
    UNIVERSITY ||..o{ ACADEMIC_CHANGE : "LOGICAL UNIVERSITY_ID"
    ACADEMIC_EVENT ||..o{ ACADEMIC_CHANGE : "LOGICAL EVENT_ID"
    TEAM_TASK ||..o{ TEAM_ACTIVITY : "LOGICAL TASK_ID"
```

[전체 SVG](assets/ERD.svg) · [전체 PNG](assets/ERD.png) · [Mermaid 원본](assets/ERD.mmd)

- ERD_01_계정: [SVG](assets/ERD_01_계정.svg) · [PNG](assets/ERD_01_계정.png) · [원본](assets/ERD_01_계정.mmd)
- ERD_02_개인일정: [SVG](assets/ERD_02_개인일정.svg) · [PNG](assets/ERD_02_개인일정.png) · [원본](assets/ERD_02_개인일정.mmd)
- ERD_03_팀: [SVG](assets/ERD_03_팀.svg) · [PNG](assets/ERD_03_팀.png) · [원본](assets/ERD_03_팀.mmd)
- ERD_04_학사: [SVG](assets/ERD_04_학사.svg) · [PNG](assets/ERD_04_학사.png) · [원본](assets/ERD_04_학사.mmd)
- ERD_05_알림: [SVG](assets/ERD_05_알림.svg) · [PNG](assets/ERD_05_알림.png) · [원본](assets/ERD_05_알림.mmd)

## 테이블과 Entity 목록

| 실제 테이블 | 한글 명칭 | 역할 | Entity |
| --- | --- | --- | --- |
| ACADEMIC_CHANGE | 학사일정 변경 이력 | 변경 전후 스냅샷과 논리 식별자 | [AcademicChange.java 4행](../../src/main/java/kr/ac/unilife/calendar/AcademicChange.java#L4) |
| ACADEMIC_EVENT | 공식 학사일정 | 대학과 수집원별 공식 일정 | [AcademicEvent.java 5행](../../src/main/java/kr/ac/unilife/calendar/AcademicEvent.java#L5) |
| ACCOUNT_RECOVERY | 계정 복구 | 복구 코드·재설정 토큰의 해시와 만료 시각 | [AccountRecovery.java 3행](../../src/main/java/kr/ac/unilife/domain/AccountRecovery.java#L3) |
| APP_USER | 사용자 | 회원가입·인증·소속 대학 | [AppUser.java 6행](../../src/main/java/kr/ac/unilife/domain/AppUser.java#L6) |
| CALENDAR_SYNC_RUN | 학사 수집 실행 | 실행 시각·상태·수집 건수 | [CalendarSyncRun.java 4행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncRun.java#L4) |
| CHAT_MESSAGE | 채팅 메시지 | 팀 대화 저장 및 순차 조회 | [ChatMessage.java 6행](../../src/main/java/kr/ac/unilife/domain/ChatMessage.java#L6) |
| COURSE | 수업 | 사용자별 주간 수업 시간표 | [Course.java 6행](../../src/main/java/kr/ac/unilife/domain/Course.java#L6) |
| HOLIDAY_YEAR_CACHE | 연간 특일 캐시 | 제공원·연도별 공휴일 JSON 스냅샷 | [HolidayYearCache.java 7행](../../src/main/java/kr/ac/unilife/holiday/HolidayYearCache.java#L7) |
| NOTIFICATION_RECEIPT | 알림 읽음 | 사용자별 파생 알림 읽음 기록 | [NotificationReceipt.java 6행](../../src/main/java/kr/ac/unilife/domain/NotificationReceipt.java#L6) |
| STUDY_SESSION | 학습 세션 | 공강에 배치한 학습 시간과 완료 상태 | [StudySession.java 4행](../../src/main/java/kr/ac/unilife/domain/StudySession.java#L4) |
| TEAM | 팀 | 팀장·참가 코드·프로젝트 마감 | [Team.java 6행](../../src/main/java/kr/ac/unilife/domain/Team.java#L6) |
| TEAM_ACTIVITY | 팀 활동 이력 | 댓글·작업 변경·삭제 당시 정보 | [TeamActivity.java 4행](../../src/main/java/kr/ac/unilife/domain/TeamActivity.java#L4) |
| TEAM_MEMBER | 팀 구성원 | 사용자와 팀의 N:M 매핑 | [TeamMember.java 6행](../../src/main/java/kr/ac/unilife/domain/TeamMember.java#L6) |
| TEAM_TASK | 팀 작업 | 담당자·마감·진행 상태 | [TeamTask.java 6행](../../src/main/java/kr/ac/unilife/domain/TeamTask.java#L6) |
| UNIVERSITY | 대학 | 학교·캠퍼스 카탈로그와 연동 상태 | [University.java 7행](../../src/main/java/kr/ac/unilife/domain/University.java#L7) |
| UNIVERSITY_CALENDAR_SOURCE | 학사일정 수집원 | 학교별 공식 수집원 및 동기화 상태 | [UniversityCalendarSource.java 5행](../../src/main/java/kr/ac/unilife/calendar/UniversityCalendarSource.java#L5) |
| USER_PREFERENCES | 사용자 개인화 | 위젯 순서 및 알림 설정 | [UserPreferences.java 3행](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L3) |
| WORK_ITEM | 개인 일정 | 과제·할 일·시험·개인 행사 통합 | [WorkItem.java 6행](../../src/main/java/kr/ac/unilife/domain/WorkItem.java#L6) |

## ACADEMIC_CHANGE 상세 명세

[AcademicChange.java 4행](../../src/main/java/kr/ac/unilife/calendar/AcademicChange.java#L4)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| AFTER_TEXT | VARCHAR | 4000 | — | — | N | — | 없음 | 변경 후 내용 사본 |
| BEFORE_TEXT | VARCHAR | 4000 | — | — | N | — | 없음 | 변경 전 내용 사본 |
| CHANGED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | N | — | 없음 | 변경 감지 시각 |
| EVENT_ID | BIGINT | — | — | — | N | — | 없음 | 학사일정 논리 식별자 |
| KIND | VARCHAR | 20 | — | — | N | — | 없음 | 유형 코드 |
| SOURCE_URL | VARCHAR | 500 | — | — | N | — | 없음 | 공식 원문 주소 |
| TITLE | VARCHAR | 500 | — | — | N | — | 없음 | 제목 |
| UNIVERSITY_ID | BIGINT | — | — | — | N | — | 없음 | 대학 식별자 |

- INDEX PRIMARY_KEY_B3 (ID ASC) · PRIMARY KEY
- INDEX IDXN0W0CHM0AAW9KL7KWPU9TVV9T (UNIVERSITY_ID ASC, CHANGED_AT ASC) · INDEX

## ACADEMIC_EVENT 상세 명세

[AcademicEvent.java 5행](../../src/main/java/kr/ac/unilife/calendar/AcademicEvent.java#L5)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| ALL_DAY | BOOLEAN | — | — | — | N | — | 없음 | 종일 일정 여부 |
| CATEGORY | VARCHAR | 30 | — | — | N | — | 없음 | 일정 분류 |
| CONTENT_HASH | VARCHAR | 64 | — | — | N | — | 없음 | 일정 내용 비교 해시 |
| DESCRIPTION | VARCHAR | 2000 | — | — | N | — | 없음 | 설명 |
| END_DATE | DATE | — | — | — | N | — | 없음 | 종료일 포함 |
| END_TIME | TIME | 정밀도 6 | — | — | Y | — | 없음 | 종료 시간 선택값 |
| EXTERNAL_KEY | VARCHAR | 100 | — | — | N | 복합 | 없음 | 수집원 안의 일정 고유 키 |
| LAST_SEEN_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 원문에서 마지막 확인한 시각 |
| SOURCE_URL | VARCHAR | 500 | — | — | N | — | 없음 | 공식 원문 주소 |
| START_DATE | DATE | — | — | — | N | — | 없음 | 시작일 |
| START_TIME | TIME | 정밀도 6 | — | — | Y | — | 없음 | 시작 시간 선택값 |
| STATUS | VARCHAR | 30 | — | — | N | — | 없음 | 상태 코드 |
| TITLE | VARCHAR | 500 | — | — | N | — | 없음 | 제목 |
| UPDATED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 갱신 시각 |
| SOURCE_ID | BIGINT | — | — | UNIVERSITY_CALENDAR_SOURCE.ID | N | 복합 | 없음 | 학사 수집원 식별자 |
| UNIVERSITY_ID | BIGINT | — | — | UNIVERSITY.ID | N | — | 없음 | 대학 식별자 |

- UNIQUE UK5KTQ90RU2REDXTWYU2NQUSHXR (SOURCE_ID, EXTERNAL_KEY)
- INDEX PRIMARY_KEY_D (ID ASC) · PRIMARY KEY
- INDEX UK5KTQ90RU2REDXTWYU2NQUSHXR_INDEX_D (SOURCE_ID ASC, EXTERNAL_KEY ASC) · UNIQUE INDEX
- INDEX IX_ACADEMIC_UNIVERSITY_DATE (UNIVERSITY_ID ASC, START_DATE ASC, END_DATE ASC) · INDEX
- INDEX FKS2NKMSXLFCLJI8YUVL0RGSJT5_INDEX_D (SOURCE_ID ASC) · INDEX
- INDEX FKH10FUOQT9MH16939DAUUKHAQ0_INDEX_D (UNIVERSITY_ID ASC) · INDEX
- FK SOURCE_ID → UNIVERSITY_CALENDAR_SOURCE.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK UNIVERSITY_ID → UNIVERSITY.ID · DELETE RESTRICT · UPDATE RESTRICT

## ACCOUNT_RECOVERY 상세 명세

[AccountRecovery.java 3행](../../src/main/java/kr/ac/unilife/domain/AccountRecovery.java#L3)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| RECOVERY_CODE_HASH | VARCHAR | 64 | — | — | Y | 단독 | 없음 | 복구 코드 SHA 256 해시 |
| RESET_EXPIRES_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 재설정 링크 만료 시각 |
| RESET_TOKEN_HASH | VARCHAR | 64 | — | — | Y | 단독 | 없음 | 재설정 토큰 SHA 256 해시 |
| USER_ID | BIGINT | — | — | APP_USER.ID | N | 단독 | 없음 | 사용자 식별자 |

- UNIQUE UKJJ8G0QI7VUDE7Q16P0D1WL52R (USER_ID)
- UNIQUE UK22KWWTSBMS0HDU92BH0V40ACO (RECOVERY_CODE_HASH)
- UNIQUE UKBQ8XXERWPWLXRQ60OTYIL21KB (RESET_TOKEN_HASH)
- INDEX UK22KWWTSBMS0HDU92BH0V40ACO_INDEX_9 (RECOVERY_CODE_HASH ASC) · UNIQUE INDEX
- INDEX UKBQ8XXERWPWLXRQ60OTYIL21KB_INDEX_9 (RESET_TOKEN_HASH ASC) · UNIQUE INDEX
- INDEX UKJJ8G0QI7VUDE7Q16P0D1WL52R_INDEX_9 (USER_ID ASC) · UNIQUE INDEX
- INDEX PRIMARY_KEY_9A (ID ASC) · PRIMARY KEY
- FK USER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## APP_USER 상세 명세

[AppUser.java 6행](../../src/main/java/kr/ac/unilife/domain/AppUser.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| EMAIL | VARCHAR | 254 | — | — | N | 단독 | 없음 | 로그인 이메일 소문자 정규화 |
| NAME | VARCHAR | 50 | — | — | N | — | 없음 | 표시 이름 |
| PASSWORD_HASH | VARCHAR | 100 | — | — | N | — | 없음 | BCrypt 비밀번호 해시 |
| CREDENTIAL_VERSION | BIGINT | — | — | — | N | — | 0 | 기존 세션 무효화용 자격 버전 |
| UNIVERSITY_ID | BIGINT | — | — | UNIVERSITY.ID | Y | — | 없음 | 대학 식별자 |

- UNIQUE UK1J9D9A06I600GD43UU3KM82JW (EMAIL)
- INDEX PRIMARY_KEY_5C (ID ASC) · PRIMARY KEY
- INDEX UK1J9D9A06I600GD43UU3KM82JW_INDEX_5 (EMAIL ASC) · UNIQUE INDEX
- INDEX FK4M0T7DNFJHAT73CRFXH6P2UAU_INDEX_7 (UNIVERSITY_ID ASC) · INDEX
- FK UNIVERSITY_ID → UNIVERSITY.ID · DELETE RESTRICT · UPDATE RESTRICT

## CALENDAR_SYNC_RUN 상세 명세

[CalendarSyncRun.java 4행](../../src/main/java/kr/ac/unilife/calendar/CalendarSyncRun.java#L4)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| CREATED_COUNT | INTEGER | — | — | — | N | — | 없음 | 새로 저장한 건수 |
| ERROR_SUMMARY | VARCHAR | 300 | — | — | Y | — | 없음 | 오류 요약 |
| FETCHED_COUNT | INTEGER | — | — | — | N | — | 없음 | 수집된 일정 건수 |
| FINISHED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 수집 종료 시각 |
| STARTED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 수집 시작 시각 |
| STATUS | VARCHAR | 30 | — | — | N | — | 없음 | 상태 코드 |
| UPDATED_COUNT | INTEGER | — | — | — | N | — | 없음 | 변경한 건수 |
| SOURCE_ID | BIGINT | — | — | UNIVERSITY_CALENDAR_SOURCE.ID | N | — | 없음 | 학사 수집원 식별자 |

- INDEX PRIMARY_KEY_5 (ID ASC) · PRIMARY KEY
- INDEX FKTDOCQMU6RHY87H6KY8YNSJXI1_INDEX_5 (SOURCE_ID ASC) · INDEX
- FK SOURCE_ID → UNIVERSITY_CALENDAR_SOURCE.ID · DELETE RESTRICT · UPDATE RESTRICT

## CHAT_MESSAGE 상세 명세

[ChatMessage.java 6행](../../src/main/java/kr/ac/unilife/domain/ChatMessage.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| BODY | VARCHAR | 2000 | — | — | N | — | 없음 | 메시지 또는 이력 내용 |
| SENT_AT | TIMESTAMP | 정밀도 6 | — | — | N | — | 없음 | 메시지 전송 일시 |
| SENDER_ID | BIGINT | — | — | APP_USER.ID | N | — | 없음 | 메시지 작성 사용자 식별자 |
| TEAM_ID | BIGINT | — | — | TEAM.ID | N | — | 없음 | 팀 식별자 |

- INDEX PRIMARY_KEY_8 (ID ASC) · PRIMARY KEY
- INDEX IX_CHAT_TEAM_ID (TEAM_ID ASC, ID ASC) · INDEX
- INDEX FK8Y11CPIN9XRPHP0TKUI2JVT2Y_INDEX_8 (SENDER_ID ASC) · INDEX
- INDEX FKHFYDJPEWKE0M092I6QXUOQNTI_INDEX_8 (TEAM_ID ASC) · INDEX
- FK TEAM_ID → TEAM.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK SENDER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## COURSE 상세 명세

[Course.java 6행](../../src/main/java/kr/ac/unilife/domain/Course.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| DAY_OF_WEEK | INTEGER | — | — | — | N | — | 없음 | 요일 1 월요일부터 7 일요일 |
| ENDS_AT | TIME | 정밀도 6 | — | — | N | — | 없음 | 종료 시각 |
| LOCATION | VARCHAR | 120 | — | — | N | — | 없음 | 수업 장소 |
| STARTS_AT | TIME | 정밀도 6 | — | — | N | — | 없음 | 시작 시각 |
| TITLE | VARCHAR | 120 | — | — | N | — | 없음 | 제목 |
| OWNER_ID | BIGINT | — | — | APP_USER.ID | N | — | 없음 | 소유 사용자 식별자 |

- INDEX PRIMARY_KEY_76 (ID ASC) · PRIMARY KEY
- INDEX IX_COURSE_OWNER_DAY (OWNER_ID ASC, DAY_OF_WEEK ASC) · INDEX
- INDEX FKDHAS1TEHUF65AFM8714MA7I21_INDEX_7 (OWNER_ID ASC) · INDEX
- FK OWNER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## HOLIDAY_YEAR_CACHE 상세 명세

[HolidayYearCache.java 7행](../../src/main/java/kr/ac/unilife/holiday/HolidayYearCache.java#L7)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | VARCHAR | 20 | Y | — | N | — | 없음 | 제공원:연도 문자열 키 |
| CACHE_YEAR | INTEGER | — | — | — | N | — | 없음 | 캐시 기준 연도 |
| EVENTS_JSON | CLOB | LOB | — | — | N | — | 없음 | 연간 특일정보 JSON 집계 |
| FETCHED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | N | — | 없음 | 캐시 수집 시각 |
| SOURCE | VARCHAR | 10 | — | — | N | — | 없음 | 특일정보 제공원 구분 |

- INDEX PRIMARY_KEY_1B (ID ASC) · PRIMARY KEY

## NOTIFICATION_RECEIPT 상세 명세

[NotificationReceipt.java 6행](../../src/main/java/kr/ac/unilife/domain/NotificationReceipt.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| EVENT_KEY | VARCHAR | 180 | — | — | N | 복합 | 없음 | 파생 알림의 사용자별 키 |
| USER_ID | BIGINT | — | — | APP_USER.ID | N | 복합 | 없음 | 사용자 식별자 |

- UNIQUE UK_NOTICE_RECEIPT (USER_ID, EVENT_KEY)
- INDEX UK_NOTICE_RECEIPT_INDEX_7 (USER_ID ASC, EVENT_KEY ASC) · UNIQUE INDEX
- INDEX PRIMARY_KEY_7D (ID ASC) · PRIMARY KEY
- INDEX FK15PY8JUHTB2GAKI1XR4A73O8G_INDEX_7 (USER_ID ASC) · INDEX
- FK USER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## STUDY_SESSION 상세 명세

[StudySession.java 4행](../../src/main/java/kr/ac/unilife/domain/StudySession.java#L4)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| DONE | BOOLEAN | — | — | — | N | — | 없음 | 학습 완료 여부 |
| ENDS_AT | TIMESTAMP | 정밀도 6 | — | — | N | — | 없음 | 종료 시각 |
| STARTS_AT | TIMESTAMP | 정밀도 6 | — | — | N | — | 없음 | 시작 시각 |
| TITLE | VARCHAR | 120 | — | — | N | — | 없음 | 제목 |
| ITEM_ID | BIGINT | — | — | WORK_ITEM.ID | Y | — | 없음 | 연결 개인 일정 선택값 |
| OWNER_ID | BIGINT | — | — | APP_USER.ID | N | — | 없음 | 소유 사용자 식별자 |

- INDEX PRIMARY_KEY_E7 (ID ASC) · PRIMARY KEY
- INDEX IDXKYPKULOYEEVYVJNENC2VCOBEU (OWNER_ID ASC, STARTS_AT ASC) · INDEX
- INDEX FKDVH76OCUP339S34PLT2CVN23M_INDEX_E (ITEM_ID ASC) · INDEX
- INDEX FKAY89NW2X4KJWS7ELULC1XIDCP_INDEX_E (OWNER_ID ASC) · INDEX
- FK ITEM_ID → WORK_ITEM.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK OWNER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## TEAM 상세 명세

[Team.java 6행](../../src/main/java/kr/ac/unilife/domain/Team.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| DEADLINE | DATE | — | — | — | N | — | 없음 | 팀 프로젝트 마감일 |
| DESCRIPTION | VARCHAR | 2000 | — | — | N | — | 없음 | 설명 |
| INVITE_CODE | VARCHAR | 32 | — | — | N | 단독 | 없음 | 팀 참가 코드 |
| NAME | VARCHAR | 120 | — | — | N | — | 없음 | 표시 이름 |
| OWNER_ID | BIGINT | — | — | APP_USER.ID | N | — | 없음 | 소유 사용자 식별자 |

- UNIQUE UKPHBGDS8F9VIEA60JW0DLLVUIV (INVITE_CODE)
- INDEX PRIMARY_KEY_2 (ID ASC) · PRIMARY KEY
- INDEX UKPHBGDS8F9VIEA60JW0DLLVUIV_INDEX_2 (INVITE_CODE ASC) · UNIQUE INDEX
- INDEX FKEJKJ16IFG7DJRCWMCKSMLNOS7_INDEX_2 (OWNER_ID ASC) · INDEX
- FK OWNER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## TEAM_ACTIVITY 상세 명세

[TeamActivity.java 4행](../../src/main/java/kr/ac/unilife/domain/TeamActivity.java#L4)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| ACTOR | VARCHAR | 50 | — | — | N | — | 없음 | 행위자 표시 이름 당시 사본 |
| BODY | VARCHAR | 2000 | — | — | N | — | 없음 | 메시지 또는 이력 내용 |
| CREATED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | N | — | 없음 | 생성 시각 |
| KIND | VARCHAR | 20 | — | — | N | — | 없음 | 유형 코드 |
| TASK_ID | BIGINT | — | — | — | Y | — | 없음 | 작업 논리 식별자 삭제 후 보존 |
| TASK_TITLE | VARCHAR | 120 | — | — | N | — | 없음 | 작업 제목 당시 사본 |
| TEAM_ID | BIGINT | — | — | TEAM.ID | N | — | 없음 | 팀 식별자 |

- INDEX PRIMARY_KEY_6 (ID ASC) · PRIMARY KEY
- INDEX IDXGW7PGPLA2QSL1R3FIVECBWV7G (TEAM_ID ASC, ID ASC) · INDEX
- INDEX FKOUDPNPO184GYV4PTHF9Y7O58E_INDEX_6 (TEAM_ID ASC) · INDEX
- FK TEAM_ID → TEAM.ID · DELETE RESTRICT · UPDATE RESTRICT

## TEAM_MEMBER 상세 명세

[TeamMember.java 6행](../../src/main/java/kr/ac/unilife/domain/TeamMember.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| TEAM_ID | BIGINT | — | — | TEAM.ID | N | 복합 | 없음 | 팀 식별자 |
| USER_ID | BIGINT | — | — | APP_USER.ID | N | 복합 | 없음 | 사용자 식별자 |

- UNIQUE UK_TEAM_MEMBER (TEAM_ID, USER_ID)
- INDEX PRIMARY_KEY_B (ID ASC) · PRIMARY KEY
- INDEX IX_MEMBER_USER (USER_ID ASC) · INDEX
- INDEX UK_TEAM_MEMBER_INDEX_B (TEAM_ID ASC, USER_ID ASC) · UNIQUE INDEX
- INDEX FK9UBP79EI4TV4CRD0R9N7U5I6E_INDEX_B (TEAM_ID ASC) · INDEX
- FK USER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK TEAM_ID → TEAM.ID · DELETE RESTRICT · UPDATE RESTRICT

## TEAM_TASK 상세 명세

[TeamTask.java 6행](../../src/main/java/kr/ac/unilife/domain/TeamTask.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| DUE_DATE | DATE | — | — | — | N | — | 없음 | 팀 작업 마감일 |
| PRIORITY | ENUM | — | — | — | N | — | 없음 | HIGH LOW NORMAL |
| STATUS | ENUM | — | — | — | N | — | 없음 | 상태 코드 |
| TITLE | VARCHAR | 120 | — | — | N | — | 없음 | 제목 |
| ASSIGNEE_ID | BIGINT | — | — | APP_USER.ID | Y | — | 없음 | 작업 담당 사용자 선택값 |
| TEAM_ID | BIGINT | — | — | TEAM.ID | N | — | 없음 | 팀 식별자 |

- INDEX PRIMARY_KEY_9 (ID ASC) · PRIMARY KEY
- INDEX IX_TASK_TEAM_DUE (TEAM_ID ASC, DUE_DATE ASC) · INDEX
- INDEX FK45QTGUQ902E2MTPWG8RXC9PIJ_INDEX_9 (ASSIGNEE_ID ASC) · INDEX
- INDEX FKNEPCOJVRR08NMBVBV74UFRCWI_INDEX_9 (TEAM_ID ASC) · INDEX
- FK TEAM_ID → TEAM.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK ASSIGNEE_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## UNIVERSITY 상세 명세

[University.java 7행](../../src/main/java/kr/ac/unilife/domain/University.java#L7)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| CALENDAR_SOURCE_URL | VARCHAR | 1000 | — | — | Y | — | 없음 | 학사일정 원문 주소 |
| CALENDAR_SUPPORT_STATUS | VARCHAR | 20 | — | — | N | — | 없음 | 학교별 자동 연동 지원 상태 |
| CAMPUS_NAME | VARCHAR | 150 | — | — | N | — | 없음 | 캠퍼스 이름 |
| CATALOG_KEY | VARCHAR | 150 | — | — | N | 단독 | 없음 | 대학 카탈로그 고유 키 |
| CREATED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | N | — | 없음 | 생성 시각 |
| NAME | VARCHAR | 200 | — | — | N | — | 없음 | 표시 이름 |
| OFFICIAL_CODE | VARCHAR | 100 | — | — | Y | — | 없음 | 공식 대학 코드 |
| OFFICIAL_WEBSITE | VARCHAR | 1000 | — | — | N | — | 없음 | 공식 홈페이지 주소 |
| REGION | VARCHAR | 100 | — | — | N | — | 없음 | 지역 |
| UPDATED_AT | TIMESTAMP TZ | 정밀도 6 | — | — | N | — | 없음 | 갱신 시각 |
| SCHOOL_TYPE | VARCHAR | 10 | — | — | Y | — | 없음 | UNIV 또는 COLLEGE |

- UNIQUE UKHVAPPRSMF7AQAP8765R1VE17P (CATALOG_KEY)
- INDEX PRIMARY_KEY_EB (ID ASC) · PRIMARY KEY
- INDEX UKHVAPPRSMF7AQAP8765R1VE17P_INDEX_E (CATALOG_KEY ASC) · UNIQUE INDEX

## UNIVERSITY_CALENDAR_SOURCE 상세 명세

[UniversityCalendarSource.java 5행](../../src/main/java/kr/ac/unilife/calendar/UniversityCalendarSource.java#L5)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| ENABLED | BOOLEAN | — | — | — | N | — | 없음 | 수집 활성화 |
| LAST_ATTEMPT_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 마지막 수집 시도 시각 |
| LAST_SUCCESSFUL_SYNC_AT | TIMESTAMP TZ | 정밀도 6 | — | — | Y | — | 없음 | 마지막 수집 성공 시각 |
| PROVIDER_TYPE | VARCHAR | 30 | — | — | N | — | 없음 | 수집 제공자 구분 |
| SOURCE_IDENTIFIER | VARCHAR | 100 | — | — | N | 복합 | 없음 | 수집원 내부 고유 이름 |
| SOURCE_URL | VARCHAR | 500 | — | — | N | — | 없음 | 공식 원문 주소 |
| SYNC_STATUS | VARCHAR | 30 | — | — | N | — | 없음 | 수집원 동기화 상태 |
| UNIVERSITY_ID | BIGINT | — | — | UNIVERSITY.ID | N | 복합 | 없음 | 대학 식별자 |

- UNIQUE UK5P0UXY6EFJKDCPF7QQICJV2DG (UNIVERSITY_ID, SOURCE_IDENTIFIER)
- INDEX UK5P0UXY6EFJKDCPF7QQICJV2DG_INDEX_1 (UNIVERSITY_ID ASC, SOURCE_IDENTIFIER ASC) · UNIQUE INDEX
- INDEX PRIMARY_KEY_1 (ID ASC) · PRIMARY KEY
- INDEX FKKMCP28T0B4NU2DO3XKYKHICL_INDEX_1 (UNIVERSITY_ID ASC) · INDEX
- FK UNIVERSITY_ID → UNIVERSITY.ID · DELETE RESTRICT · UPDATE RESTRICT

## USER_PREFERENCES 상세 명세

[UserPreferences.java 3행](../../src/main/java/kr/ac/unilife/domain/UserPreferences.java#L3)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | APP_USER.ID 논리 참조 FK 없음 |
| ACADEMIC_NOTICES | BOOLEAN | — | — | — | N | — | 없음 | 학사 변경 알림 사용 |
| DEADLINE_NOTICES | BOOLEAN | — | — | — | N | — | 없음 | 마감 알림 사용 |
| LEAD_DAYS | INTEGER | — | — | — | N | — | 없음 | 마감 알림 선행 일수 |
| STUDY_NOTICES | BOOLEAN | — | — | — | N | — | 없음 | 학습 알림 사용 |
| TEAM_NOTICES | BOOLEAN | — | — | — | N | — | 없음 | 팀 알림 사용 |
| WIDGETS | VARCHAR | 160 | — | — | N | — | 없음 | 위젯 식별자 순서 CSV |

- INDEX PRIMARY_KEY_20 (ID ASC) · PRIMARY KEY

## WORK_ITEM 상세 명세

[WorkItem.java 6행](../../src/main/java/kr/ac/unilife/domain/WorkItem.java#L6)

| 컬럼명 | 실제 자료형 | 길이 또는 정밀도 | PK | FK | NULL 허용 | UNIQUE | DB DEFAULT | 의미 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ID | BIGINT | — | Y | — | N | — | 없음 | 기본 식별자 · IDENTITY 증가 1 |
| DUE_AT | TIMESTAMP | 정밀도 6 | — | — | N | — | 없음 | 개인 일정 마감 일시 |
| KIND | ENUM | — | — | — | N | — | 없음 | 유형 코드 |
| NOTES | VARCHAR | 2000 | — | — | N | — | 없음 | 일정 메모 |
| PRIORITY | ENUM | — | — | — | N | — | 없음 | HIGH LOW NORMAL |
| STATUS | ENUM | — | — | — | N | — | 없음 | 상태 코드 |
| TITLE | VARCHAR | 120 | — | — | N | — | 없음 | 제목 |
| COURSE_ID | BIGINT | — | — | COURSE.ID | Y | — | 없음 | 연결 수업 선택값 |
| OWNER_ID | BIGINT | — | — | APP_USER.ID | N | — | 없음 | 소유 사용자 식별자 |

- INDEX PRIMARY_KEY_E (ID ASC) · PRIMARY KEY
- INDEX IX_ITEM_OWNER_DUE (OWNER_ID ASC, DUE_AT ASC) · INDEX
- INDEX FKIE0P0N95VFMVM26OD6388K7RU_INDEX_E (COURSE_ID ASC) · INDEX
- INDEX FKG4RTDCVEVWOUSER8W976CQB2X_INDEX_E (OWNER_ID ASC) · INDEX
- FK COURSE_ID → COURSE.ID · DELETE RESTRICT · UPDATE RESTRICT
- FK OWNER_ID → APP_USER.ID · DELETE RESTRICT · UPDATE RESTRICT

## 관계와 무결성의 핵심

- APP_USER ↔ ACCOUNT_RECOVERY는 사용자당 복구 설정 0 또는 1개다. USER_ID 단독 UNIQUE와 FK가 함께 있다.
- APP_USER ↔ TEAM은 TEAM_MEMBER를 통해 N:M이다. 멤버 ID를 PK로 두고 (TEAM_ID,USER_ID)를 복합 UNIQUE로 둔다.
- 수업·학습·팀 작업의 선택 연결은 COURSE_ID·ITEM_ID·ASSIGNEE_ID가 NULL 허용인 점과 함께 읽는다.
- USER_PREFERENCES.ID → APP_USER.ID, ACADEMIC_CHANGE.UNIVERSITY_ID/EVENT_ID, TEAM_ACTIVITY.TASK_ID는 실제 FK가 없는 논리적 관계다. 이름이 *_ID라는 이유로 FK라고 답하면 안 된다.
- 모든 물리 FK는 ENFORCED=YES, UPDATE/DELETE RESTRICT다. JPA cascade 전체 삭제나 ON DELETE CASCADE라고 설명하지 않는다. 내보낸 SCRIPT의 NOCHECK는 복원 구문이며 현재 제약 비활성화를 뜻하지 않는다.
- PK가 모두 자동 증가는 아니다. HOLIDAY_YEAR_CACHE.ID는 제공원:연도 문자열이고 USER_PREFERENCES.ID는 사용자 ID를 직접 대입한다. 나머지 16개는 IDENTITY다.
- 실제 DB DEFAULT는 CREDENTIAL_VERSION의 0이다. Java의 boolean·문자열 초기값을 SQL DEFAULT라고 표시하지 않는다. ENUM은 PRIORITY·STATUS·KIND의 허용값을 DB 자료형으로 제한한다.

## CRUD와 트랜잭션

| 구분 | 예 | 실제 처리 | 근거 |
| --- | --- | --- | --- |
| Create | 회원가입·일정·팀·학습 | new Entity → 필드 검증 → save 또는 saveAndFlush | [PlannerService.java 45행](../../src/main/java/kr/ac/unilife/service/PlannerService.java#L45) |
| Read | 본인 일정·소속 팀·대학 일정 | Repository 조건 → 서비스에서 View Map 변환 | [ItemRepository.java 5행](../../src/main/java/kr/ac/unilife/domain/ItemRepository.java#L5) |
| Update | 프로필·상태·기존 일정 | 트랜잭션 안 관리 Entity 변경 감지 또는 save | [AccountService.java 42행](../../src/main/java/kr/ac/unilife/service/AccountService.java#L42) |
| Delete | 수업·일정·팀 | 선택 관계 null 해제 또는 자식부터 순서 삭제 | [TeamService.java 75행](../../src/main/java/kr/ac/unilife/service/TeamService.java#L75) |

수업 삭제 시 WorkItem.course를 해제하고, 일정 삭제 시 StudySession.item을 해제한다. 팀 삭제는 활동 → 채팅 → 작업 → 멤버 → 팀 순서다. 소유권·배정 팀원 조건·시간 충돌·날짜 순서는 서비스에서 검사하며 CHECK 0개와 구분한다. 특정 팀·사용자 쓰기에 비관적 잠금이 있지만 모든 개인 일정의 편집 충돌을 검출하지 않는다.

## 설계 장점과 한계

**해석:** WorkItem.kind 통합은 중복 CRUD를 줄이고, TEAM_MEMBER 분리는 N:M 중복 가입 제약을 명확하게 한다. 소유자+요일·소유자+마감·팀+마감·팀+메시지 ID·대학+기간 인덱스는 실제 조회 조건과 연결된다. 성능 측정 없이 조회가 빠르다는 수치를 주장하지 않는다.

1NF: 일반 도메인을 행으로 분리했지만 WIDGETS CSV와 EVENTS_JSON 반복 집합 저장은 엄밀한 관계형 정규화 예외다. 2NF: 단일 PK를 쓰며 TEAM_MEMBER 자연 후보 키도 복합 UNIQUE로 관리한다. 3NF: 대학·사용자·수업은 분리했지만 SOURCE_ID가 대학을 결정하는데 ACADEMIC_EVENT가 UNIVERSITY_ID도 보관하는 중복 종속이 있다. 이력의 행위자·제목·변경 전후 텍스트는 당시 스냅샷 보존용 비정규화다.

개선 제안은 위젯 매핑 테이블, 수집원과 대학 일치 제약, 논리 관계의 FK/삭제 정책 명시, 날짜 CHECK, 명시적 마이그레이션과 외부 DB 전환, @Version 도입이다. 이 문서 작업에서는 하나도 적용하지 않았다.

## 보안과 백업

BCrypt 비밀번호, 무작위 복구 값 SHA-256, 소유자·팀 소속 조회, Validation 및 바인딩 JPQL을 사용한다. 백업 스크립트는 파일이 열려 있으면 거절하는 오프라인 ZIP·해시 검증 방식이다. 정기 백업 실행과 실제 복구 완료를 이번에 확인하지 않았고 운영 파일을 복원하지 않았다.

[database-backup.py 40행](../../scripts/database-backup.py#L40) / [RecoveryService.java 86행](../../src/main/java/kr/ac/unilife/service/RecoveryService.java#L86)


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
