-- Holiday surcharge entered per meal by the consultant (there is no holiday list); taxed like the other charges.
ALTER TABLE meal_prices
    ADD COLUMN holiday_surcharge numeric(24, 0) NOT NULL DEFAULT 0 CHECK (holiday_surcharge >= 0);

-- Replace the total check so the total also includes the holiday surcharge. Existing rows have 0, so they still pass.
DO $$
DECLARE
    total_check text;
BEGIN
    SELECT conname INTO total_check
    FROM pg_constraint
    WHERE conrelid = 'meal_prices'::regclass
        AND contype = 'c'
        AND pg_get_constraintdef(oid) LIKE '%rounding_difference%';
    IF total_check IS NOT NULL THEN
        EXECUTE format('ALTER TABLE meal_prices DROP CONSTRAINT %I', total_check);
    END IF;
END $$;

ALTER TABLE meal_prices
    ADD CONSTRAINT meal_prices_total_composition_check CHECK (
        total = dish_amount + service_amount + delivery_fee + surcharge + holiday_surcharge + tax_amount
            + rounding_difference
    );
