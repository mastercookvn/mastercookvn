CREATE OR REPLACE FUNCTION check_payment_allocation_total() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    targets uuid[];
    target uuid;
    expected numeric;
    allocated numeric;
BEGIN
    IF TG_TABLE_NAME = 'payment_transactions' THEN
        targets := ARRAY[NEW.id];
    ELSIF TG_OP = 'DELETE' THEN
        targets := ARRAY[OLD.transaction_id];
    ELSIF TG_OP = 'UPDATE' THEN
        targets := ARRAY[OLD.transaction_id, NEW.transaction_id];
    ELSE
        targets := ARRAY[NEW.transaction_id];
    END IF;
    PERFORM id FROM payment_transactions WHERE id = ANY(targets) ORDER BY id FOR UPDATE;
    FOR target IN SELECT DISTINCT unnest(targets)
    LOOP
        IF EXISTS (
            SELECT 1 FROM payment_allocations a
            JOIN payment_transactions t ON t.id = a.transaction_id
            JOIN contracts c ON c.id = t.contract_id
            JOIN meals m ON m.id = a.meal_id
            WHERE t.id = target AND m.order_id <> c.order_id
        ) THEN
            RAISE EXCEPTION 'Payment allocation belongs to a different contract'
                USING ERRCODE = '23514', CONSTRAINT = 'payment_allocation_same_contract';
        END IF;
        SELECT amount INTO expected FROM payment_transactions
            WHERE id = target AND status = 'SUCCEEDED';
        IF expected IS NOT NULL THEN
            SELECT coalesce(sum(amount), 0) INTO allocated FROM payment_allocations
                WHERE transaction_id = target;
            IF expected <> allocated THEN
                RAISE EXCEPTION 'Successful payment allocations must equal the transaction amount'
                    USING ERRCODE = '23514', CONSTRAINT = 'payment_allocation_total';
            END IF;
        END IF;
    END LOOP;
    RETURN NULL;
END;
$$;
