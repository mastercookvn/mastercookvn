CREATE TABLE refund_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    contract_id uuid NOT NULL REFERENCES contracts,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    transaction_id uuid UNIQUE REFERENCES payment_transactions,
    PRIMARY KEY (actor_id, request_key)
);
