ALTER TABLE site_surveys
    ADD COLUMN agreed_surcharge numeric(24, 0) NOT NULL DEFAULT 0 CHECK (agreed_surcharge >= 0),
    ADD COLUMN surcharge_reason text;

CREATE UNIQUE INDEX survey_answers_order_unique ON survey_answers (survey_id, sort_order);

CREATE TABLE meal_manual_equipment (
    meal_id uuid NOT NULL REFERENCES meals,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity >= 0),
    PRIMARY KEY (meal_id, equipment_type_id)
);
