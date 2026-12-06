CREATE TABLE refresh_sessions (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now(),
    account_id uuid NOT NULL REFERENCES accounts(id),
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    CHECK (expires_at > created_at)
);

CREATE INDEX refresh_sessions_account_idx ON refresh_sessions(account_id);

CREATE TABLE refresh_tokens (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now(),
    session_id uuid NOT NULL REFERENCES refresh_sessions(id),
    token_hash varchar(64) NOT NULL UNIQUE,
    consumed_at timestamptz
);

CREATE INDEX refresh_tokens_session_idx ON refresh_tokens(session_id);
