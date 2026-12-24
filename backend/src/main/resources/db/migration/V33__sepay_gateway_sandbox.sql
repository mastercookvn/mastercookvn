ALTER TABLE online_payment_requests
    ADD COLUMN channel text NOT NULL DEFAULT 'LEGACY_BANK_TRANSFER'
    CHECK (channel IN ('LEGACY_BANK_TRANSFER', 'SEPAY_SANDBOX'));

ALTER TABLE online_payment_requests ADD CONSTRAINT online_request_channel_unique UNIQUE (id, channel);

CREATE TABLE sepay_gateway_events (
    provider_transaction_id uuid PRIMARY KEY,
    provider_transaction_code text NOT NULL UNIQUE,
    provider_order_id uuid NOT NULL UNIQUE,
    provider_order_code text NOT NULL UNIQUE,
    request_id uuid NOT NULL UNIQUE REFERENCES online_payment_requests,
    channel text NOT NULL CHECK (channel = 'SEPAY_SANDBOX'),
    amount numeric(24,0) NOT NULL CHECK (amount > 0),
    currency text NOT NULL CHECK (currency = 'VND'),
    occurred_at timestamptz NOT NULL,
    transaction_id uuid NOT NULL UNIQUE REFERENCES payment_transactions,
    FOREIGN KEY (request_id, channel) REFERENCES online_payment_requests (id, channel)
);
