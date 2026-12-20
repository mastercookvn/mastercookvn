CREATE TABLE meal_progress_commands (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    meal_id uuid NOT NULL REFERENCES meals,
    action text NOT NULL CHECK (action IN ('START_PREPARATION', 'START_SERVICE', 'FINISH_SERVICE')),
    content_snapshot text NOT NULL,
    PRIMARY KEY (actor_id, request_key)
);

CREATE TABLE meal_progress_events (
    id uuid PRIMARY KEY,
    meal_id uuid NOT NULL REFERENCES meals,
    action text NOT NULL CHECK (action IN ('START_PREPARATION', 'START_SERVICE', 'FINISH_SERVICE')),
    previous_status text NOT NULL,
    next_status text NOT NULL,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    recorded_at timestamptz NOT NULL
);

CREATE TABLE equipment_issue_revisions (
    id uuid PRIMARY KEY,
    issue_id uuid NOT NULL REFERENCES equipment_issues,
    revision integer NOT NULL CHECK (revision > 0),
    action text NOT NULL CHECK (action IN ('DRAFT', 'CANCEL', 'ISSUE')),
    content_snapshot text NOT NULL,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    recorded_at timestamptz NOT NULL,
    UNIQUE (issue_id, revision)
);
