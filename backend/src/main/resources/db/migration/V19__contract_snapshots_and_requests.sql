ALTER TABLE contracts
    ADD COLUMN quotation_valid_until timestamptz,
    ADD COLUMN required_deposit numeric(24, 0) CHECK (required_deposit >= 0),
    ADD COLUMN issued_by_id uuid REFERENCES accounts;

CREATE TABLE contract_issuance_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    order_id uuid NOT NULL REFERENCES orders,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    contract_id uuid REFERENCES contracts,
    PRIMARY KEY (actor_id, request_key)
);

ALTER TABLE orders
    ADD COLUMN rejected_by_id uuid REFERENCES accounts,
    ADD COLUMN rejected_at timestamptz,
    ADD CONSTRAINT order_rejection_actor_time CHECK ((rejected_by_id IS NULL) = (rejected_at IS NULL));
