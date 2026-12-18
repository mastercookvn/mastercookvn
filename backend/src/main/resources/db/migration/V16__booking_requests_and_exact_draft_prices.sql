ALTER TABLE orders ADD COLUMN notes text;
CREATE TABLE booking_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    order_id uuid UNIQUE REFERENCES orders,
    PRIMARY KEY (actor_id, request_key)
);

CREATE TABLE order_short_menu_warnings (
    order_id uuid NOT NULL REFERENCES orders,
    meal_id uuid NOT NULL REFERENCES meals,
    PRIMARY KEY (order_id, meal_id)
);

ALTER TABLE meal_prices
    ALTER COLUMN service_amount TYPE numeric(48, 16),
    ALTER COLUMN delivery_fee TYPE numeric(48, 16),
    ALTER COLUMN surcharge TYPE numeric(48, 16),
    ALTER COLUMN tax_amount TYPE numeric(48, 16),
    ALTER COLUMN rounding_difference TYPE numeric(48, 16);
