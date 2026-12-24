# SePay Sandbox Checkout Design

## Intent and approved scope

The publicly deployed MastercookVN application is a teaching/demo application,
not real customer accounting. Teachers use normal demo contracts and simulate
online payments without transferring money. Verified simulated receipts may
fund and activate those contracts.

The customer-facing payment action remains “Thanh toán”. The user clarified
that the learning application should retain its normal payment wording while
opening SePay sandbox checkout for convenient simulation, rather than requiring
a QR transfer and separate simulation in the SePay dashboard. A browser return
never constitutes proof of payment.

## Approaches

- **Selected:** sandbox-only online checkout in the existing teaching deployment.
  This preserves the normal contract journey and avoids a separate teacher app.
- Separate sandbox deployment/database: useful for a real-money application,
  but unnecessary for this explicitly demo-only deployment.
- Mixed real and simulated accounting: out of scope; it would require explicit
  contract segregation and reporting isolation.

## Contract and constraints

Preserve UC-HD-03, BR01, BR07, BR08 and BR11: ownership, exact whole-dong
amounts, per-meal allocations, supplemental deposits, confirmation-dependent
activation, request lifetime TS07, independent hold deadline TS06, and late
receipt/refund handling.

Sandbox must be explicitly enabled server-side. Production checkout is not
implemented by changing a URL. Persist provider/environment identity so gateway
notifications cannot settle legacy bank-transfer requests. Use separate sandbox
credentials and a separately configured IPN secret; never expose either secret.
Document that this deployment's ledger represents simulated demo money only.

In sandbox-only mode, all new online requests use the gateway sandbox adapter;
disable legacy bank-transfer request creation and reject legacy bank webhook
recording. Existing pending legacy requests cannot be paid through the new
checkout and are never silently converted; customers create a fresh sandbox
request. Preserve historical receipts without rewriting them.

## Provider integration

Official references, read on 2026-12-24:

- https://developer.sepay.vn/vi/cong-thanh-toan/sandbox.md
- https://developer.sepay.vn/vi/cong-thanh-toan/API/don-hang/form-thanh-toan.md
- https://developer.sepay.vn/vi/cong-thanh-toan/IPN.md

The backend prepares ordered form fields and signs them using the documented
HMAC-SHA256/Base64 algorithm. The browser submits a POST form to the fixed
`https://pay-sandbox.sepay.vn/v1/checkout/init` endpoint. The merchant identifier
and per-request signature are public form data; signing keys remain server-only.
Keep credentials and signed checkout data out of logs.

Use a stable unique invoice reference, fixed amount, VND, PURCHASE, Vietnamese
checkout language, and configured public success/error/cancel URLs identifying
the local payment request. Do not accept arbitrary callback URLs from clients.
Do not use the existing VietQR image URL as a navigation target.

## Persistence and notification processing

Add a gateway-specific IPN payload and endpoint, distinct from the native
bank-transfer webhook. Require the documented SECRET_KEY authentication mode
and compare `X-Secret-Key` securely.

Validate ORDER_PAID, CAPTURED, PAYMENT, APPROVED, order and transaction currency,
both amounts, invoice reference and provider/environment before recording.
Use gateway-native UUID/string event identities rather than coercing them into
the old numeric bank-event identity. Persist unique gateway order/transaction
identities and enforce immutable replay evidence.

Derive provider/environment from persisted request identity, not notification
claims. Enforce unique local invoice references and sandbox-scoped provider order
and transaction identities. Compare immutable payment facts for replay, excluding
delivery timestamps and other mutable notification metadata.

Record verified receipts and allocations atomically under the existing contract
locking protocol. Concurrent/repeated deliveries must not duplicate funds.
Reject changed replay payloads and mismatched references or amounts.
Preserve late receipt accounting without restoring expired holds.
Non-payment notification types must not create receipts.

Return HTTP 200 after successful commit or an identical duplicate. Reject invalid
authentication and invalid payment facts explicitly; transient database failures
must remain non-200 and retryable rather than being acknowledged and lost.

## Frontend and returns

Retain the existing backend request/status boundary and remote contract refresh.
Keep the normal “Thanh toán” form action. Identify sandbox mode in configuration
and technical documentation without renaming the customer payment button.
Preserve idempotency keys across failed creation retries and prevent duplicate
in-flight submissions.

On return, recover the request identity, query its authorized backend status,
and poll while pending. Refresh contract data after verified success. Error or
cancel redirects do not overwrite server payment status. Support reloads and
do not trust success parameters supplied by the browser.

## Verification and documentation

Test signed checkout creation, missing configuration, ownership/retry safety,
successful IPN recording, invalid authentication, reference/amount/currency/status
mismatches, altered and duplicate notifications, concurrent delivery, environment
separation, and existing expiry/allocation rules. Test frontend form submission
and return/status handling without client-side success fabrication.

Regenerate API types from the review OpenAPI contract. Update configuration
examples without credentials, backend/API feature documentation, and business
wording that presently requires direct QR transfers. Delegate report alignment
as required by the repository.

Run backend formatting/checks, PostgreSQL integration verification, API-review
verification, and relevant frontend formatting/lint/typecheck/tests/build.
Report unavailable services or credentials separately from passing local tests.

## Remaining implementation decisions and acceptance

The builder chooses minimal feature-local DTO/persistence boundaries consistent
with the codebase, checks current quick-start/flow documentation for any further
requirements, and avoids external provider calls inside database locks.

Actual provider acceptance requires sandbox merchant credentials and a public
IPN URL configured in SePay with SECRET_KEY authentication. Do not open tunnels,
alter external merchant settings, or claim provider acceptance without evidence.
Provide exact manual testing steps if these are unavailable.

The user approved this design and in-place implementation in the existing checkout.
