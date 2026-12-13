-- author_id and actor_id become null when an account is deleted: the history stays readable
CREATE TABLE comments (
    id         BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_id    BIGINT      NOT NULL REFERENCES cards (id) ON DELETE CASCADE,
    author_id  BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    content    TEXT        NOT NULL CHECK (btrim(content) <> '' AND char_length(content) <= 5000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    edited_at  TIMESTAMPTZ
);

CREATE INDEX ix_comments_card ON comments (card_id, created_at);
CREATE INDEX ix_comments_author ON comments (author_id);

CREATE TABLE activities (
    id         BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id   BIGINT      NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    card_id    BIGINT      REFERENCES cards (id) ON DELETE SET NULL,
    actor_id   BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    type       VARCHAR(40) NOT NULL CHECK (type <> ''),
    payload    JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_activities_board ON activities (board_id, created_at DESC);
CREATE INDEX ix_activities_card ON activities (card_id, created_at DESC);
CREATE INDEX ix_activities_actor ON activities (actor_id);

CREATE TABLE notifications (
    id           BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipient_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type         VARCHAR(20) NOT NULL CHECK (type IN ('ASSIGNED', 'MENTIONED', 'DUE_SOON')),
    payload      JSONB       NOT NULL DEFAULT '{}'::jsonb,
    read         BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_notifications_recipient ON notifications (recipient_id, created_at DESC);
CREATE INDEX ix_notifications_unread ON notifications (recipient_id) WHERE NOT read;
