---
order: 46
---

# SePay Payment Gateway Sandbox

This integration is for the **publicly deployed teaching/demo application**.
Its normal “Thanh toán” button opens SePay's sandbox checkout so teachers can
simulate payment there. No real bank transfer or separate dashboard simulation
is needed. Its ledger and resulting contract activation represent demo money.
Do not enable it against real customer accounting.

## Configure

Load the placeholders from `backend/.env.example` through your normal deployment secret
configuration (copying a file alone does not load it into Spring):

- `SEPAY_GATEWAY_ENABLED=true`
- `SEPAY_GATEWAY_DEMO_ONLY=true`
- `SEPAY_GATEWAY_MERCHANT_ID`: sandbox merchant ID.
- `SEPAY_GATEWAY_SECRET_KEY`: sandbox merchant secret (`spsk_test_...`).
- `SEPAY_GATEWAY_IPN_SECRET`: independent, long random secret.
- `SEPAY_GATEWAY_FRONTEND_BASE_URL`: publicly reachable HTTPS frontend origin,
  without path, query, or fragment.

Enable Payment Gateway Sandbox in your SePay merchant account. In **Cổng thanh
toán → Cấu hình → IPN**, select **SECRET_KEY** authentication and enter the same
independent IPN secret. Configure the public backend URL:

`https://your-api.example/api/v1/payments/sepay/sandbox/ipn`

The merchant signing/API key and IPN authentication key are **different secrets**.
Do not put either in `NEXT_PUBLIC_*`, logs, screenshots, source control or chat.
The public merchant identifier and per-request signature are expected form data.

The checkout action is fixed to
`https://pay-sandbox.sepay.vn/v1/checkout/init`; there is no configurable
production-host override. Browser requests still call Spring directly using
the existing bearer/CORS boundary. The backend prepares the documented ordered
form fields and HMAC-SHA256/Base64 signature; the browser submits a native POST.
No network call occurs while a contract database lock is held.

## State and migration

V33 marks existing requests `LEGACY_BANK_TRANSFER`. New sandbox requests use
`SEPAY_SANDBOX`, a stable unique invoice reference and fixed expected allocations.
Sandbox IPNs cannot fund legacy requests. While gateway mode is enabled, the old
bank-transfer webhook refuses recording. Historical receipts remain unchanged;
old pending QR requests must be replaced with newly created sandbox requests.

Only `ORDER_PAID`, `CAPTURED`, `PAYMENT`, `APPROVED` with matching order/transaction
VND amounts and a persisted sandbox invoice can record a receipt. Gateway UUID
and string identities have their own uniqueness constraints; they are not
converted into numeric bank webhook IDs. Replays compare immutable payment
facts, not delivery timestamps. One request accepts one gateway receipt.

IPNs return HTTP 200 `{"success":true}` after commit or an identical duplicate.
Wrong/missing authentication returns 401; invalid payment facts return 400;
changed/second receipts conflict. Database errors remain non-200 so delivery can
be retried. Unsupported notification types, including void/refund events, are
rejected without recording a payment; automatic gateway refunds are not implemented.

TS07 expiry does not extend TS06 holds. Verified late payments remain receivable
and use the existing refund-obligation rules without reviving reservations.
Returns go to `/payment-return?requestId=...&outcome=...`; the outcome parameter
is never proof of payment. This page uses authorized status reads and polling.
Teachers must remain logged in (or sign in again) to read their request status.
No server-side lookup is required by the documented IPN/form integration; this
implementation waits for a verified IPN rather than trusting a browser return.

## Teacher acceptance

1. Apply migrations to an isolated test database first and run backend checks.
2. Supply sandbox credentials and the public frontend/API URLs. Configure the
   sandbox IPN above; localhost alone cannot receive provider notifications.
3. Log in as the owning demo customer, issue a contract through the usual
   consultant journey, and confirm its current version.
4. Click **Thanh toán** for the deposit. Confirm that navigation reaches
   `pay-sandbox.sepay.vn`, not a VietQR image URL or a live checkout host.
5. Use SePay's sandbox checkout simulation. Do not send any real money.
6. Return to MastercookVN. Pending means the IPN has not yet been verified;
   success must appear only after it is recorded. Check the contract's paid
   amount, per-meal allocations and activation.
7. Replay the same IPN from provider delivery logs: retain exactly one gateway
   event, payment and allocation set. A changed amount/reference or wrong IPN
   secret must be rejected. Test expiry separately: no expired hold is restored.

Local fixtures verify payload/signature behavior but are not provider acceptance.
Actual SePay credentials and a reachable configured IPN are necessary to establish
interoperability. This task does not create merchant credentials or expose tunnels.

## Official references

Checked 2026-12-24, source: SePay Developer:

- https://developer.sepay.vn/vi/cong-thanh-toan/sandbox.md
- https://developer.sepay.vn/vi/cong-thanh-toan/API/don-hang/form-thanh-toan.md
- https://developer.sepay.vn/vi/cong-thanh-toan/IPN.md
- https://developer.sepay.vn/vi/cong-thanh-toan/bat-dau.md
- https://developer.sepay.vn/vi/cong-thanh-toan/luong-thanh-toan.md

The form reference specifies the canonical signed field order. Some quick-start
examples use a different order; this implementation follows the dedicated form
reference and preserves that order during POST submission.
