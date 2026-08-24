CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE repair_objects (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    address VARCHAR(500) NOT NULL,
    description TEXT NOT NULL,
    planned_start_date DATE NOT NULL,
    planned_end_date DATE NOT NULL,
    created_by BIGINT NOT NULL REFERENCES users (id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_object_dates CHECK (planned_end_date >= planned_start_date)
);

CREATE TABLE object_members (
    id BIGSERIAL PRIMARY KEY,
    object_id BIGINT NOT NULL REFERENCES repair_objects (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_object_user UNIQUE (object_id, user_id),
    CONSTRAINT chk_member_role CHECK (role IN ('CUSTOMER', 'EXECUTOR'))
);

CREATE TABLE work_cards (
    id BIGSERIAL PRIMARY KEY,
    object_id BIGINT NOT NULL REFERENCES repair_objects (id),
    assigned_executor_id BIGINT NOT NULL REFERENCES users (id),
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    deadline DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_work_card_price CHECK (price >= 0),
    CONSTRAINT chk_work_card_status CHECK (
        status IN (
            'PLANNED',
            'IN_PROGRESS',
            'ON_REVIEW',
            'REWORK',
            'AWAITING_PAYMENT',
            'PAID'
        )
    )
);

CREATE TABLE work_submissions (
    id BIGSERIAL PRIMARY KEY,
    work_card_id BIGINT NOT NULL REFERENCES work_cards (id),
    submitted_by BIGINT NOT NULL REFERENCES users (id),
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE media_attachments (
    id BIGSERIAL PRIMARY KEY,
    submission_id BIGINT NOT NULL REFERENCES work_submissions (id),
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL UNIQUE,
    mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_media_size CHECK (file_size > 0 AND file_size <= 10485760)
);

CREATE TABLE card_comments (
    id BIGSERIAL PRIMARY KEY,
    work_card_id BIGINT NOT NULL REFERENCES work_cards (id),
    author_id BIGINT NOT NULL REFERENCES users (id),
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE status_events (
    id BIGSERIAL PRIMARY KEY,
    work_card_id BIGINT NOT NULL REFERENCES work_cards (id),
    changed_by BIGINT NOT NULL REFERENCES users (id),
    old_status VARCHAR(30) NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    comment TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_object_members_user ON object_members (user_id);
CREATE INDEX idx_work_cards_object ON work_cards (object_id);
CREATE INDEX idx_work_submissions_card ON work_submissions (work_card_id);
CREATE INDEX idx_media_submission ON media_attachments (submission_id);
CREATE INDEX idx_comments_card ON card_comments (work_card_id);
CREATE INDEX idx_status_events_card ON status_events (work_card_id);
