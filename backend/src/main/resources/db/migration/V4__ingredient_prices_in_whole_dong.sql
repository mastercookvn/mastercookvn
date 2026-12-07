ALTER TABLE ingredients
    ALTER COLUMN current_price TYPE numeric(24, 0) USING round(current_price);

ALTER TABLE ingredient_purchase_lines
    ALTER COLUMN unit_price TYPE numeric(24, 0) USING round(unit_price);

ALTER TABLE price_proposal_lines
    ALTER COLUMN previous_price TYPE numeric(24, 0) USING round(previous_price),
    ALTER COLUMN proposed_price TYPE numeric(24, 0) USING round(proposed_price),
    ALTER COLUMN selected_price TYPE numeric(24, 0) USING round(selected_price);
