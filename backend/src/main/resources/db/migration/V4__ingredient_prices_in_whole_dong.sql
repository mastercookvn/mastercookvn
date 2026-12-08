-- Ingredient prices, purchase unit prices and price proposals become whole VND.
-- Existing values are never rounded here: purchase lines and proposals feed closed inventory periods, and
-- changing them silently would alter closed results. If any fractional value exists, the migration stops so
-- that an approved conversion (with reopening and reclosing of affected periods) can be planned first.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM ingredients WHERE current_price <> trunc(current_price))
        OR EXISTS (SELECT 1 FROM ingredient_purchase_lines WHERE unit_price <> trunc(unit_price))
        OR EXISTS (
            SELECT 1 FROM price_proposal_lines
            WHERE previous_price <> trunc(previous_price)
                OR proposed_price <> trunc(proposed_price)
                OR selected_price <> trunc(selected_price)
        )
    THEN
        RAISE EXCEPTION 'V4 stopped: fractional ingredient, purchase or proposal prices exist. '
            'Convert them under an approved legacy-data plan before migrating; values are not rounded automatically.';
    END IF;
END
$$;

-- All values are integral at this point, so the type change is exact.
ALTER TABLE ingredients
    ALTER COLUMN current_price TYPE numeric(24, 0);

ALTER TABLE ingredient_purchase_lines
    ALTER COLUMN unit_price TYPE numeric(24, 0);

ALTER TABLE price_proposal_lines
    ALTER COLUMN previous_price TYPE numeric(24, 0),
    ALTER COLUMN proposed_price TYPE numeric(24, 0),
    ALTER COLUMN selected_price TYPE numeric(24, 0);
