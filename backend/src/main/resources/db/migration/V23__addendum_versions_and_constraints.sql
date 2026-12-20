CREATE TABLE addendum_versions (
    addendum_id uuid PRIMARY KEY REFERENCES addenda,
    content_version text NOT NULL CHECK (length(content_version) = 64),
    reason text NOT NULL CHECK (length(trim(reason)) > 0),
    funding_floor numeric(24, 0) NOT NULL CHECK (funding_floor >= 0),
    applied_at timestamptz,
    cancelled_at timestamptz,
    cancelled_by_id uuid REFERENCES accounts
);

CREATE TABLE addendum_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    meal_id uuid NOT NULL REFERENCES meals,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    addendum_id uuid REFERENCES addenda,
    PRIMARY KEY (actor_id, request_key)
);
