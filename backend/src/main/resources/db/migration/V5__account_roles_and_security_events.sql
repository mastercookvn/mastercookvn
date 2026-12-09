INSERT INTO roles (id, version, code, name)
VALUES
    ('03a90a32-0ed5-4a4b-b819-624da86992a1', 0, 'CUSTOMER', 'Customer'),
    ('03a90a32-0ed5-4a4b-b819-624da86992a2', 0, 'BRANCH_MANAGER', 'Branch manager'),
    ('03a90a32-0ed5-4a4b-b819-624da86992a3', 0, 'CONSULTANT', 'Consultant'),
    ('03a90a32-0ed5-4a4b-b819-624da86992a4', 0, 'ACCOUNTANT', 'Accountant'),
    ('03a90a32-0ed5-4a4b-b819-624da86992a5', 0, 'STOREKEEPER', 'Storekeeper'),
    ('03a90a32-0ed5-4a4b-b819-624da86992a6', 0, 'HR_MANAGER', 'HR manager')
ON CONFLICT (code) DO NOTHING;

CREATE TABLE account_security_events (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    occurred_at timestamptz NOT NULL,
    actor_id uuid REFERENCES accounts(id),
    subject_id uuid NOT NULL REFERENCES accounts(id),
    action text NOT NULL
);

CREATE INDEX account_security_events_subject_time_idx
    ON account_security_events (subject_id, occurred_at);
