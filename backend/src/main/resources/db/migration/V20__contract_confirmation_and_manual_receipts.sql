ALTER TABLE document_confirmations ADD COLUMN content_version text;

CREATE TABLE manual_payment_requests (
    actor_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    contract_id uuid NOT NULL REFERENCES contracts,
    fingerprint text NOT NULL CHECK (length(fingerprint) = 64),
    transaction_id uuid REFERENCES payment_transactions,
    PRIMARY KEY (actor_id, request_key)
);

CREATE TABLE payment_refund_obligations (
    allocation_id uuid PRIMARY KEY REFERENCES payment_allocations,
    amount numeric(24, 0) NOT NULL CHECK (amount > 0),
    reason text NOT NULL
);

CREATE FUNCTION check_payment_allocation_contract() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM payment_transactions t
        JOIN contracts c ON c.id = t.contract_id
        JOIN meals m ON m.order_id = c.order_id
        WHERE t.id = NEW.transaction_id AND m.id = NEW.meal_id
    ) THEN
        RAISE EXCEPTION 'Payment allocation belongs to a different contract'
            USING ERRCODE = '23514', CONSTRAINT = 'payment_allocation_same_contract';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER payment_allocation_contract
BEFORE INSERT OR UPDATE ON payment_allocations
FOR EACH ROW EXECUTE FUNCTION check_payment_allocation_contract();

CREATE FUNCTION check_payment_allocation_total() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    target uuid;
    expected numeric;
    allocated numeric;
BEGIN
    IF TG_TABLE_NAME = 'payment_transactions' THEN
        target := NEW.id;
    ELSIF TG_OP = 'DELETE' THEN
        target := OLD.transaction_id;
    ELSE
        target := NEW.transaction_id;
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
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER payment_transaction_allocation_total
AFTER INSERT OR UPDATE ON payment_transactions
DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_payment_allocation_total();

CREATE CONSTRAINT TRIGGER payment_lines_allocation_total
AFTER INSERT OR UPDATE OR DELETE ON payment_allocations
DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_payment_allocation_total();
