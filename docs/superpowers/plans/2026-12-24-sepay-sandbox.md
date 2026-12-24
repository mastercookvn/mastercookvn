# SePay Sandbox Checkout Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Teachers click “Thanh toán”, complete SePay Sandbox checkout, and see verified simulated receipts update demo contracts.

**Architecture:** Add a sandbox gateway adapter with ordered, server-signed form data and a separate IPN boundary. Persist gateway identity and record receipts under existing contract locks, reusing allocation/activation policy. Keep browser returns read-only.

**Tech Stack:** Existing Java/Spring/PostgreSQL backend and Next.js/React frontend; standard JCA signing.

**Spec:** `docs/superpowers/specs/2026-12-24-sepay-sandbox-design.md`

## Global Constraints

- Teaching/demo deployment only; simulated receipts may activate normal demo contracts.
- Keep button wording “Thanh toán”; never require real money.
- Server-only secrets; fixed sandbox checkout host; separate IPN secret.
- Preserve UC-HD-03, BR01, BR07, BR08, BR11, TS06 and TS07.
- Do not convert legacy pending requests or rewrite historical receipts.
- Regenerate `web/src/lib/api/schema.ts`, never hand-edit it.
- No automatic external merchant configuration, tunnels, or credentials in Git.

## Review Focus

- Returning before IPN arrival must show pending and keep polling.
- Reloads and creation retries must not create duplicate payment requests.
- Expired or already-paid requests must not expose a new payable form.
- Changed replay facts or a second transaction for one request must not double collect.
- Sandbox mode must reject legacy notifications and legacy pending checkout requests.

## Files and responsibilities

Backend paths below are relative to `backend/src/main/java/mastercookvn/mastercookvn/payments/`.
Frontend paths are relative to `web/src/`.

- `SePayGatewayConfiguration.java`: explicit sandbox mode and private credentials/public return base.
- `SePayGatewayCheckout.java`: ordered signed form generation and configuration validation.
- `SePayGatewayDtos.java`: checkout fields and native nested IPN payload.
- `SePayGatewayNotifications.java`: authentication and payment-fact validation.
- `SePayGatewayRecorder.java`: gateway replay and atomic receipt persistence.
- `SePayGatewayController.java`: public provider endpoint, shared review contract.
- Existing `OnlinePayments`, `OnlinePaymentRequest`, repository, policy and DTOs:
  persisted provider/environment and authorized checkout projection.
- Existing `OnlinePaymentLedger`: expose shared receipt/allocation writing without
  coercing gateway identity into numeric bank events.
- Existing `PaymentNotifications`: disable legacy funding in sandbox mode.
- New versioned migration: provider identity and gateway event uniqueness.
- `features/contracts/components/payment/PaymentCheckout.tsx`: ordered form,
  submission guard, authorized return recovery and polling.
- `lib/remote/contracts.ts`: payment-neutral naming and retry-safe creation.
- API types, relevant README/config examples and business/report documents.

### Task 1: Signed sandbox checkout creation

**Interfaces:** Produce `CheckoutForm(action, fields)` with an ordered list of
`CheckoutField(name, value)`; add nullable `checkout` to `OnlinePaymentView`.
Persist sandbox identity separately from legacy QR requests.

- [ ] Add `SePayGatewayCheckoutTest`: assert fixed sandbox action, exact ordered
      field list, documented signing fixture, VND/PURCHASE, server-controlled return
      request identity, and absence of secrets in returned data.
- [ ] Run the focused test and confirm failure before implementation.
- [ ] Implement configuration, DTOs, checkout signing and request creation.
      Add migration using the next unused version; old rows retain legacy identity.
      Generate form only for pending, unexpired sandbox requests. Maintain existing
      contract locking, actor/key replay and allocation validation.
- [ ] Add tests for missing credentials, production-key rejection, stable replay,
      changed payload rejection and legacy request isolation; run focused tests.

### Task 2: Verified gateway IPN and atomic receipts

**Interfaces:** `SePayGatewayNotifications.notification(String secret,
GatewayNotification input)` verifies documented payload; transactional recorder
uses local invoice reference and persisted sandbox identity. Endpoint:
`POST /api/v1/payments/sepay/sandbox/ipn`, operationId `sePaySandboxIpn`,
returns `PaymentAcknowledgement(true)` only after successful commit.

- [ ] Add failing gateway verifier tests for valid nested payload, missing/wrong
      secret, invalid statuses, amount/currency/reference mismatch.
- [ ] Implement separate gateway authentication/payload validation and recorder.
      Use UUID/string provider identities with database uniqueness. Share existing
      allocation and activation behavior, not the bank-webhook payload or event ID.
- [ ] Add integration tests for successful activation, identical duplicate,
      changed replay, second transaction, unknown/legacy reference, concurrent
      delivery, ownership, and late receipt/refund behavior.
- [ ] Add HTTP tests for unauthenticated IPN access with secret authentication,
      invalid secret rejection, and no receipt creation for invalid notifications.
- [ ] Disable legacy notification recording in sandbox mode and test it.
- [ ] Run focused unit and PostgreSQL tests; verify one ledger entry/allocation
      set after repeated/concurrent delivery and non-200 on transient failures.

### Task 3: Browser checkout and return/status handling

**Interfaces:** Consume generated `OnlinePaymentView.checkout`; submit fields in
returned order to the fixed sandbox host. Reuse `getOnlinePaymentRequest` and
`refreshRemote`; browser query parameters never write payment success.

- [ ] Add failing `PaymentCheckout.test.tsx` cases for “Thanh toán”, ordered POST
      form, pending submission, restored return identity, delayed IPN, and errors.
- [ ] Update the existing component to show checkout instead of treating
      `qrPayload` as checkout. Keep submission disabled while creating a request.
      Retain the original idempotency key on uncertain retry.
- [ ] Recover request identity after redirects/reloads; check contract identity
      and authorized status before using it. Poll pending status and refresh
      contracts on verified success; never infer success from return outcome.
- [ ] Test expiry, paid requests, failed polling, cancel/error return, forged
      return status and foreign-contract request identity.
- [ ] Generate API types from running `api-review`; run frontend focused tests,
      lint and typecheck.

### Task 4: Documentation, report alignment and final verification

**Interfaces:** No new runtime interfaces. Configuration examples contain
placeholders only and explain merchant secret versus independent IPN secret.

- [ ] Update backend README/architecture and configuration examples with sandbox
      mode, credentials, public return URL and exact IPN URL/auth setup.
- [ ] Update business QR-only wording and API inventory; delegate report sync
      as required by root instructions. Keep BR/UC semantics unchanged.
- [ ] Document teacher acceptance: create/confirm contract, click “Thanh toán”,
      simulate at sandbox checkout, verify IPN/status/activation, replay, and late
      notification behavior. State absent credentials/services explicitly.
- [ ] Run `just backend::format`, `just backend::check`,
      `./mvnw -B -ntp -pl backend -am -Pintegration-test verify`,
      `./mvnw -B -ntp -pl backend -am -Papi-review verify` and relevant frontend
      formatting/lint/typecheck/tests/build. Record exact results and blockers.
- [ ] Review complete diff for leaked secrets, cross-environment settlement,
      changed business rules and unrelated edits. Request one final code review.

## Execution

Track progress here. Do not commit unrelated existing untracked skill files.
Implementation commits, if requested, use conventional scopes `backend`, `web`,
`docs` or `repo`. No commit is necessary merely to start implementation.
