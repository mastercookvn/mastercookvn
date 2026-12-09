CREATE SEQUENCE equipment_purchase_code_seq;
CREATE SEQUENCE equipment_issue_code_seq;

ALTER TABLE equipment_purchases
    ADD COLUMN notes text,
    ADD COLUMN idempotency_key uuid UNIQUE;

ALTER TABLE equipment_purchase_lines
    ADD COLUMN name_snapshot text,
    ADD COLUMN unit_snapshot text;

UPDATE equipment_purchase_lines line
SET name_snapshot = type.name,
    unit_snapshot = type.unit
FROM equipment_types type
WHERE type.id = line.equipment_type_id;

ALTER TABLE equipment_purchase_lines
    ALTER COLUMN name_snapshot SET NOT NULL,
    ALTER COLUMN unit_snapshot SET NOT NULL;

ALTER TABLE equipment_issue_lines
    ADD COLUMN planned_quantity integer,
    ADD COLUMN name_snapshot text,
    ADD COLUMN unit_snapshot text;

UPDATE equipment_issue_lines line
SET planned_quantity = line.quantity,
    name_snapshot = type.name,
    unit_snapshot = type.unit
FROM equipment_types type
WHERE type.id = line.equipment_type_id;

ALTER TABLE equipment_issue_lines
    ALTER COLUMN planned_quantity SET NOT NULL,
    ALTER COLUMN name_snapshot SET NOT NULL,
    ALTER COLUMN unit_snapshot SET NOT NULL,
    ADD CHECK (planned_quantity >= 0);

ALTER TABLE equipment_damage_handling
    ADD COLUMN idempotency_key uuid UNIQUE;

ALTER TABLE count_reports
    ADD COLUMN idempotency_key uuid;

UPDATE count_reports SET status = 'CONFIRMED' WHERE status NOT IN ('DRAFT', 'CONFIRMED');

ALTER TABLE count_reports
    ADD CHECK (status IN ('DRAFT', 'CONFIRMED'));
