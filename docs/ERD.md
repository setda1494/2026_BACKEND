# 데이터 모델

과제·할 일·시험·학사 일정은 WorkItem.kind로 통합한다. 수업 1건은 매주 1회 요일/시간이다.
같은 수업이 주 2회라면 두 행으로 등록한다. 학기/휴강 반복 예외는 후속 범위.

```mermaid
erDiagram
    APP_USER ||--o| ACCOUNT_RECOVERY : recovers
    ACCOUNT_RECOVERY {
        bigint id PK
        bigint user_id FK,UK
        varchar recovery_code_hash UK
        varchar reset_token_hash UK
        timestamp reset_expires_at
    }
    APP_USER ||--o{ NOTIFICATION_RECEIPT : reads
    APP_USER ||--o{ CHAT_MESSAGE : sends
    TEAM ||--o{ CHAT_MESSAGE : contains
    NOTIFICATION_RECEIPT {
        bigint id PK
        bigint user_id FK
        varchar event_key
    }
    CHAT_MESSAGE {
        bigint id PK
        bigint team_id FK
        bigint sender_id FK
        varchar body
        timestamp sent_at
    }
    APP_USER ||--o{ COURSE : owns
    APP_USER ||--o{ WORK_ITEM : owns
    COURSE o|--o{ WORK_ITEM : relates
    APP_USER ||--o{ TEAM : leads
    TEAM ||--|{ TEAM_MEMBER : includes
    APP_USER ||--o{ TEAM_MEMBER : joins
    TEAM ||--o{ TEAM_TASK : contains
    APP_USER o|--o{ TEAM_TASK : assigned
    APP_USER {
        bigint id PK
        varchar email UK
        bigint credential_version
        varchar password_hash
        varchar name
    }
    COURSE {
        bigint id PK
        bigint owner_id FK
        varchar title
        int day_of_week
        time starts_at
        time ends_at
        varchar location
    }
    WORK_ITEM {
        bigint id PK
        bigint owner_id FK
        bigint course_id FK
        varchar kind
        varchar title
        timestamp due_at
        varchar priority
        varchar status
        varchar notes
    }
    TEAM {
        bigint id PK
        bigint owner_id FK
        varchar invite_code UK
        varchar name
        date deadline
        varchar description
    }
    TEAM_MEMBER {
        bigint id PK
        bigint team_id FK
        bigint user_id FK
    }
    TEAM_TASK {
        bigint id PK
        bigint team_id FK
        bigint assignee_id FK
        varchar title
        date due_date
        varchar priority
        varchar status
    }
```

모든 PK는 IDENTITY. 이메일은 소문자 정규화 UNIQUE. (team_id,user_id) UNIQUE.
개인 목록 owner_id/due_at, 시간표 owner_id/day_of_week, 팀 작업 team_id/due_date 인덱스.
관계는 LAZY, 컨트롤러에 필요한 화면 값은 트랜잭션 내부에서 변환.
팀 삭제는 작업→멤버→팀 순서, 수업 삭제는 WorkItem.course 해제 후 삭제.

추가 제약: NotificationReceipt (user_id,event_key) 복합 UNIQUE. ChatMessage (team_id,id) 인덱스.
읽음 키는 사용자별 복합 유일값이며 event_key 단독으로 유일한 것은 아니다.
