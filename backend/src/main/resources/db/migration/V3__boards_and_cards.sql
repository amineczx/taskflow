CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE boards (
    id           BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT       NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    title        VARCHAR(120) NOT NULL CHECK (btrim(title) <> ''),
    color        CHAR(7)      NOT NULL CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),
    archived     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_boards_workspace ON boards (workspace_id, archived, title);
CREATE INDEX ix_boards_updated_at ON boards (updated_at DESC);

-- decimal positions: an item is moved by taking the middle of its two neighbours, without renumbering
CREATE TABLE board_lists (
    id         BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id   BIGINT         NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    title      VARCHAR(120)   NOT NULL CHECK (btrim(title) <> ''),
    position   NUMERIC(38, 18) NOT NULL CHECK (position > 0),
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX ix_board_lists_board ON board_lists (board_id, position);

CREATE TABLE cards (
    id                   BIGINT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    list_id              BIGINT          NOT NULL REFERENCES board_lists (id) ON DELETE CASCADE,
    title                VARCHAR(200)    NOT NULL CHECK (btrim(title) <> ''),
    description          TEXT            CHECK (char_length(description) <= 10000),
    position             NUMERIC(38, 18) NOT NULL CHECK (position > 0),
    due_date             TIMESTAMPTZ,
    due_reminder_sent_at TIMESTAMPTZ,
    assignee_id          BIGINT          REFERENCES users (id) ON DELETE SET NULL,
    archived             BOOLEAN         NOT NULL DEFAULT FALSE,
    version              BIGINT          NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at           TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE INDEX ix_cards_list ON cards (list_id, archived, position);
CREATE INDEX ix_cards_assignee ON cards (assignee_id);
CREATE INDEX ix_cards_due_date ON cards (due_date) WHERE due_date IS NOT NULL AND NOT archived;
CREATE INDEX ix_cards_title_trgm ON cards USING gin (lower(title) gin_trgm_ops);
CREATE INDEX ix_cards_description_trgm ON cards USING gin (lower(description) gin_trgm_ops);

CREATE TABLE labels (
    id       BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id BIGINT      NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    name     VARCHAR(40) NOT NULL CHECK (btrim(name) <> ''),
    color    CHAR(7)     NOT NULL CHECK (color ~ '^#[0-9A-Fa-f]{6}$')
);

CREATE UNIQUE INDEX ux_labels_board_name ON labels (board_id, lower(name));

CREATE TABLE card_labels (
    card_id  BIGINT NOT NULL REFERENCES cards (id) ON DELETE CASCADE,
    label_id BIGINT NOT NULL REFERENCES labels (id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, label_id)
);

CREATE INDEX ix_card_labels_label ON card_labels (label_id);

CREATE TABLE checklist_items (
    id       BIGINT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_id  BIGINT          NOT NULL REFERENCES cards (id) ON DELETE CASCADE,
    text     VARCHAR(200)    NOT NULL CHECK (btrim(text) <> ''),
    done     BOOLEAN         NOT NULL DEFAULT FALSE,
    position NUMERIC(38, 18) NOT NULL CHECK (position > 0)
);

CREATE INDEX ix_checklist_items_card ON checklist_items (card_id, position);
