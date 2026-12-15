-- 초기 스키마 (User·Todo 엔티티, 기존 Prisma 스키마와 같은 구조)
-- 스키마를 바꿀 때는 이 파일을 고치지 말고 V2__설명.sql 같은 새 파일을 추가

CREATE TABLE users (
    id         VARCHAR(255)                NOT NULL,
    email      VARCHAR(255)                NOT NULL,
    password   VARCHAR(255)                NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE todos (
    id             VARCHAR(255)                NOT NULL,
    user_id        VARCHAR(255)                NOT NULL,
    text           TEXT                        NOT NULL,
    completed      BOOLEAN                     NOT NULL,
    -- 레거시: 마이그레이션 전 탭 구분. 이후에는 scheduled_date 만 사용
    category       VARCHAR(255)                NOT NULL,
    -- KST 기준 날짜 — 탭/롤링의 기준
    scheduled_date DATE,
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_todos PRIMARY KEY (id),
    CONSTRAINT fk_todos_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_todos_user_id ON todos (user_id);
CREATE INDEX idx_todos_user_id_scheduled_date ON todos (user_id, scheduled_date);
