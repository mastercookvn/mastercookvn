-- Ingredient purchases: replay protection for creation and the last editor.
ALTER TABLE ingredient_purchases
    ADD COLUMN idempotency_key uuid UNIQUE,
    ADD COLUMN updated_by_id uuid REFERENCES accounts,
    ADD COLUMN updated_at timestamptz,
    ADD CHECK ((updated_by_id IS NULL) = (updated_at IS NULL));

CREATE INDEX ingredient_purchases_code_idx ON ingredient_purchases (code text_pattern_ops);

-- Replaying a closure or a price decision with the same key returns the stored result.
ALTER TABLE inventory_periods
    ADD COLUMN close_idempotency_key uuid UNIQUE,
    ADD CHECK (status IS NOT DISTINCT FROM 'CLOSED' OR close_idempotency_key IS NULL);

ALTER TABLE price_proposal_lines
    ADD COLUMN decision_idempotency_key uuid UNIQUE,
    ADD CHECK (status IS NOT NULL OR decision_idempotency_key IS NULL);

CREATE INDEX price_proposal_lines_ingredient_idx ON price_proposal_lines (ingredient_id);

ALTER TABLE price_proposal_batches
    ADD CHECK (source IN ('SCHEDULED', 'ON_DEMAND')),
    ADD CHECK (status IN ('OPEN', 'COMPLETED'));

-- Audit trail for returning a submitted count to the storekeeper and reopening a closed period.
CREATE TABLE inventory_period_events (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    period_id uuid NOT NULL REFERENCES inventory_periods,
    event_type text NOT NULL CHECK (event_type IN ('RETURNED_TO_COUNT', 'REOPENED')),
    reason text NOT NULL CHECK (btrim(reason) <> ''),
    actor_id uuid NOT NULL REFERENCES accounts,
    occurred_at timestamptz NOT NULL,
    idempotency_key uuid UNIQUE
);

CREATE INDEX inventory_period_events_period_idx ON inventory_period_events (period_id, occurred_at);
