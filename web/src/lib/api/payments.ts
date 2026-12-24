import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-HD-03, 04, 07: online checkout, manual payments, refunds and transactions.
// Provider webhooks and gateway IPNs are never called by the browser.

export const listTransactions = (
  contractId: string,
  query: QueryOf<"transactions"> = {}
) =>
  apiRequest<ResultOf<"transactions">>({
    method: HTTP_METHOD.Get,
    path: `/contracts/${contractId}/transactions`,
    query,
  });

export const recordManualPayment = (
  contractId: string,
  idempotencyKey: string,
  body: BodyOf<"manual">
) =>
  apiRequest<ResultOf<"manual">>({
    method: HTTP_METHOD.Post,
    path: `/contracts/${contractId}/manual-payments`,
    idempotencyKey,
    body,
  });

export const requestOnlinePayment = (
  contractId: string,
  idempotencyKey: string,
  body: BodyOf<"online">
) =>
  apiRequest<ResultOf<"online">>({
    method: HTTP_METHOD.Post,
    path: `/contracts/${contractId}/online-payment-requests`,
    idempotencyKey,
    body,
  });

export const getOnlinePaymentRequest = (requestId: string) =>
  apiRequest<ResultOf<"onlineStatus">>({
    method: HTTP_METHOD.Get,
    path: `/online-payment-requests/${requestId}`,
  });

export const listRefundObligations = (query: QueryOf<"refundDue"> = {}) =>
  apiRequest<ResultOf<"refundDue">>({
    method: HTTP_METHOD.Get,
    path: "/refund-obligations",
    query,
  });

export const recordRefund = (
  contractId: string,
  idempotencyKey: string,
  body: BodyOf<"refund">
) =>
  apiRequest<ResultOf<"refund">>({
    method: HTTP_METHOD.Post,
    path: `/contracts/${contractId}/refunds`,
    idempotencyKey,
    body,
  });
