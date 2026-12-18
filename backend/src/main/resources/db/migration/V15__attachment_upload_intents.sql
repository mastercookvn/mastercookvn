CREATE TABLE attachment_uploads (
    id uuid PRIMARY KEY,
    uploaded_by_id uuid NOT NULL REFERENCES accounts,
    request_key uuid NOT NULL,
    purpose text NOT NULL CHECK (purpose IN (
        'DISH_IMAGE', 'SIGNED_CONTRACT', 'SIGNED_ADDENDUM', 'PAYMENT_EVIDENCE', 'REFUND_EVIDENCE'
    )),
    content_digest text NOT NULL CHECK (length(content_digest) = 64),
    storage_key text NOT NULL UNIQUE,
    original_name text NOT NULL,
    content_type text NOT NULL,
    size bigint NOT NULL CHECK (size > 0 AND size <= 10485760),
    created_at timestamptz NOT NULL,
    attachment_id uuid UNIQUE REFERENCES attachments,
    UNIQUE (uploaded_by_id, request_key)
);

ALTER TABLE attachments ADD COLUMN purpose text NOT NULL DEFAULT 'DISH_IMAGE';
ALTER TABLE attachments ADD CONSTRAINT attachments_purpose_check CHECK (purpose IN (
    'DISH_IMAGE', 'SIGNED_CONTRACT', 'SIGNED_ADDENDUM', 'PAYMENT_EVIDENCE', 'REFUND_EVIDENCE'
));

UPDATE attachments a SET purpose = CASE WHEN d.addendum_id IS NULL
    THEN 'SIGNED_CONTRACT' ELSE 'SIGNED_ADDENDUM' END
FROM document_confirmations d WHERE d.signed_attachment_id = a.id;

UPDATE attachments a SET purpose = CASE WHEN t.type = 'REFUND'
    THEN 'REFUND_EVIDENCE' ELSE 'PAYMENT_EVIDENCE' END
FROM payment_transactions t WHERE t.evidence_attachment_id = a.id;
