CREATE TABLE staff_assignment_commands (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    assignment_id uuid REFERENCES staff_assignments,
    PRIMARY KEY (actor_id, request_key)
);

CREATE TABLE staff_assignment_audit (
    assignment_id uuid PRIMARY KEY REFERENCES staff_assignments,
    updated_by_id uuid NOT NULL REFERENCES accounts,
    updated_at timestamptz NOT NULL,
    cancelled_by_id uuid REFERENCES accounts,
    cancelled_at timestamptz,
    CHECK ((cancelled_by_id IS NULL) = (cancelled_at IS NULL))
);

CREATE TABLE staff_assignment_events (
    id uuid PRIMARY KEY,
    assignment_id uuid NOT NULL REFERENCES staff_assignments,
    action text NOT NULL CHECK (action IN ('CREATE', 'UPDATE', 'CANCEL')),
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    recorded_at timestamptz NOT NULL,
    content_snapshot text NOT NULL
);
