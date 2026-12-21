ALTER TABLE business_settings ADD COLUMN revision bigint GENERATED ALWAYS AS IDENTITY UNIQUE;

CREATE TABLE target_food_cost_acceptances (
    id uuid PRIMARY KEY,
    source_period_id uuid NOT NULL REFERENCES inventory_periods,
    source_month date NOT NULL CHECK (EXTRACT(DAY FROM source_month) = 1),
    source_close_key uuid NOT NULL,
    target_food_cost numeric(18, 8) NOT NULL CHECK (target_food_cost > 0),
    settings_id uuid NOT NULL UNIQUE REFERENCES business_settings,
    effective_at timestamptz NOT NULL,
    accepted_by_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    UNIQUE (accepted_by_id, request_key)
);
