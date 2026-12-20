CREATE TABLE cancellation_requests (
    id uuid PRIMARY KEY,
    order_id uuid NOT NULL REFERENCES orders,
    requested_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL CHECK (expires_at > requested_at),
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    content_version text NOT NULL CHECK (length(content_version) = 64),
    content_snapshot text NOT NULL,
    confirmed_at timestamptz,
    confirmed_by_id uuid REFERENCES accounts,
    CHECK ((confirmed_at IS NULL) = (confirmed_by_id IS NULL))
);
CREATE INDEX cancellation_requests_order_time ON cancellation_requests(order_id, requested_at DESC);

CREATE TABLE cancellation_commands (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    kind text NOT NULL CHECK (kind IN ('REQUEST', 'CONFIRM', 'NO_SHOW')),
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    cancellation_request_id uuid REFERENCES cancellation_requests,
    PRIMARY KEY (actor_id, request_key)
);
