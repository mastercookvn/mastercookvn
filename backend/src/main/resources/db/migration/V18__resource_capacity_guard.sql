CREATE TABLE resource_capacity_guard (
    id integer PRIMARY KEY CHECK (id = 1)
);
INSERT INTO resource_capacity_guard (id) VALUES (1);

CREATE TABLE staff_capacity_reservations (
    meal_id uuid NOT NULL REFERENCES meals(id),
    contract_id uuid NOT NULL REFERENCES contracts(id),
    position text NOT NULL CHECK (position IN ('SERVER', 'COOK', 'DRIVER', 'COUNTER')),
    quantity integer NOT NULL CHECK (quantity >= 0),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL CHECK (ends_at > starts_at),
    status text NOT NULL CHECK (status IN ('TEMPORARY', 'CONFIRMED', 'RELEASED')),
    temporary_expires_at timestamptz,
    PRIMARY KEY (meal_id, position),
    CHECK (status <> 'TEMPORARY' OR temporary_expires_at IS NOT NULL)
);
CREATE INDEX staff_capacity_reservations_window
    ON staff_capacity_reservations (starts_at, ends_at) WHERE status <> 'RELEASED';
