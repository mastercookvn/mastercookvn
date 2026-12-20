CREATE TABLE settlement_events (
    id uuid PRIMARY KEY,
    meal_id uuid NOT NULL REFERENCES meals,
    action text NOT NULL CHECK (action IN ('CLOSE', 'REOPEN')),
    reason text NOT NULL,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    recorded_at timestamptz NOT NULL,
    content_snapshot text NOT NULL
);

CREATE TABLE settlement_commands (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    meal_id uuid NOT NULL REFERENCES meals,
    content_snapshot text NOT NULL,
    PRIMARY KEY (actor_id, request_key)
);
