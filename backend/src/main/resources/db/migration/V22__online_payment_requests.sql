CREATE TABLE online_payment_requests (
    id uuid PRIMARY KEY,
    actor_id uuid NOT NULL REFERENCES accounts,
    contract_id uuid NOT NULL REFERENCES contracts,
    request_key uuid NOT NULL,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    amount numeric(24,0) NOT NULL CHECK (amount > 0),
    provider_code text NOT NULL UNIQUE,
    qr_payload text NOT NULL,
    expires_at timestamptz NOT NULL,
    transaction_id uuid REFERENCES payment_transactions,
    UNIQUE(actor_id, request_key)
);

CREATE TABLE online_payment_allocations (
    request_id uuid NOT NULL REFERENCES online_payment_requests,
    meal_id uuid NOT NULL REFERENCES meals,
    amount numeric(24,0) NOT NULL CHECK (amount > 0),
    PRIMARY KEY(request_id, meal_id)
);

CREATE TABLE sepay_payment_events (
    event_id bigint PRIMARY KEY,
    request_id uuid NOT NULL REFERENCES online_payment_requests,
    amount numeric(24,0) NOT NULL CHECK (amount > 0),
    bank_reference text NOT NULL UNIQUE,
    occurred_at timestamptz NOT NULL,
    transaction_id uuid NOT NULL UNIQUE REFERENCES payment_transactions
);
