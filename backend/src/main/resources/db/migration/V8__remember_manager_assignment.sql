ALTER TABLE account_administration_guard
    ADD COLUMN manager_ever_assigned boolean NOT NULL DEFAULT false;

UPDATE account_administration_guard
SET manager_ever_assigned = true
WHERE EXISTS (
    SELECT 1 FROM account_roles assignment
    JOIN roles role ON role.id = assignment.role_id
    WHERE role.code = 'BRANCH_MANAGER'
) OR EXISTS (
    SELECT 1 FROM account_security_events
    WHERE action IN (
        'BOOTSTRAP_BRANCH_MANAGER', 'CREATE_INTERNAL_ACCOUNT', 'UPDATE_ACCOUNT',
        'LOCK_ACCOUNT', 'UNLOCK_ACCOUNT', 'RESET_PASSWORD', 'RECOVER_BRANCH_MANAGER'
    )
);

CREATE FUNCTION remember_manager_assignment() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM roles WHERE id = NEW.role_id AND code = 'BRANCH_MANAGER') THEN
        UPDATE account_administration_guard SET manager_ever_assigned = true WHERE id = 1;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER remember_manager_assignment
AFTER INSERT OR UPDATE ON account_roles
FOR EACH ROW EXECUTE FUNCTION remember_manager_assignment();
