CREATE SEQUENCE order_code_seq;
CREATE SEQUENCE contract_number_seq;

ALTER TABLE orders
    ADD COLUMN notes text,
    ADD COLUMN idempotency_key uuid UNIQUE,
    ADD COLUMN acceptance_idempotency_key uuid UNIQUE,
    ADD COLUMN temporary_hold_expires_at timestamptz,
    ADD CHECK (acceptance_idempotency_key IS NULL OR temporary_hold_expires_at IS NOT NULL);

ALTER TABLE meals
    ADD COLUMN menu_set_id uuid REFERENCES menu_sets;

CREATE TABLE meal_equipment_demands (
    meal_id uuid NOT NULL REFERENCES meals,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity >= 0),
    PRIMARY KEY (meal_id, equipment_type_id)
);
