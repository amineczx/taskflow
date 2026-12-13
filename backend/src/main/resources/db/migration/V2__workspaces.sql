CREATE TABLE workspaces (
    id         BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(80) NOT NULL CHECK (btrim(name) <> ''),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_workspaces_name ON workspaces (name);

CREATE TABLE workspace_members (
    id           BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT      NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id      BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role         VARCHAR(10) NOT NULL CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER', 'VIEWER')),
    joined_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (workspace_id, user_id)
);

CREATE INDEX ix_workspace_members_user ON workspace_members (user_id);

-- ownership is never granted by invitation, only transferred
CREATE TABLE invitations (
    id           BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT       NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    invited_by   BIGINT       REFERENCES users (id) ON DELETE SET NULL,
    email        VARCHAR(254) NOT NULL,
    token_hash   CHAR(64)     NOT NULL UNIQUE,
    role         VARCHAR(10)  NOT NULL CHECK (role IN ('ADMIN', 'MEMBER', 'VIEWER')),
    status       VARCHAR(10)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'EXPIRED')),
    expires_at   TIMESTAMPTZ  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_invitations_workspace ON invitations (workspace_id, status, created_at);
CREATE INDEX ix_invitations_invited_by ON invitations (invited_by);
-- a single pending invitation per address and workspace
CREATE UNIQUE INDEX ux_invitations_pending ON invitations (workspace_id, lower(email)) WHERE status = 'PENDING';
