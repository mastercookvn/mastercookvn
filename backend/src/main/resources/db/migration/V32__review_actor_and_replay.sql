CREATE TABLE review_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    meal_id uuid NOT NULL REFERENCES meals,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    review_id uuid REFERENCES reviews,
    PRIMARY KEY (actor_id, request_key)
);
