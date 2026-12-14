import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-HD-01, 02, 05, 06, 08: contracts, addenda, meal cancellations, no-shows and settlements.

export const previewContract = (orderId: string, body: BodyOf<"preview">) =>
  apiRequest<ResultOf<"preview">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/contract-preview`,
    body,
  });

export const issueContract = (
  orderId: string,
  idempotencyKey: string,
  body: BodyOf<"issue">
) =>
  apiRequest<ResultOf<"issue">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/contract`,
    idempotencyKey,
    body,
  });

export const listContracts = (query: QueryOf<"contracts"> = {}) =>
  apiRequest<ResultOf<"contracts">>({
    method: HTTP_METHOD.Get,
    path: "/contracts",
    query,
  });

export const getContract = (contractId: string) =>
  apiRequest<ResultOf<"contract">>({
    method: HTTP_METHOD.Get,
    path: `/contracts/${contractId}`,
  });

export const confirmContractOnline = (
  contractId: string,
  body: BodyOf<"confirm">
) =>
  apiRequest<ResultOf<"confirm">>({
    method: HTTP_METHOD.Post,
    path: `/contracts/${contractId}/online-confirmation`,
    body,
  });

export const confirmContractOnPaper = (
  contractId: string,
  body: BodyOf<"paper">
) =>
  apiRequest<ResultOf<"paper">>({
    method: HTTP_METHOD.Post,
    path: `/contracts/${contractId}/paper-confirmation`,
    body,
  });

export const listAddenda = (
  contractId: string,
  query: QueryOf<"addenda"> = {}
) =>
  apiRequest<ResultOf<"addenda">>({
    method: HTTP_METHOD.Get,
    path: `/contracts/${contractId}/addenda`,
    query,
  });

export const getAddendum = (addendumId: string) =>
  apiRequest<ResultOf<"addendum">>({
    method: HTTP_METHOD.Get,
    path: `/addenda/${addendumId}`,
  });

export const previewAddendum = (
  mealId: string,
  body: BodyOf<"previewAddendum">
) =>
  apiRequest<ResultOf<"previewAddendum">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/addendum-preview`,
    body,
  });

export const createAddendum = (
  mealId: string,
  idempotencyKey: string,
  body: BodyOf<"createAddendum">
) =>
  apiRequest<ResultOf<"createAddendum">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/addenda`,
    idempotencyKey,
    body,
  });

export const confirmAddendumOnline = (
  addendumId: string,
  body: BodyOf<"confirmAddendum">
) =>
  apiRequest<ResultOf<"confirmAddendum">>({
    method: HTTP_METHOD.Post,
    path: `/addenda/${addendumId}/online-confirmation`,
    body,
  });

export const confirmAddendumOnPaper = (
  addendumId: string,
  body: BodyOf<"paperAddendum">
) =>
  apiRequest<ResultOf<"paperAddendum">>({
    method: HTTP_METHOD.Post,
    path: `/addenda/${addendumId}/paper-confirmation`,
    body,
  });

export const cancelAddendum = (addendumId: string) =>
  apiRequest<ResultOf<"cancelAddendum">>({
    method: HTTP_METHOD.Post,
    path: `/addenda/${addendumId}/cancellation`,
  });

export const listCancellationRequests = (
  orderId: string,
  query: QueryOf<"cancellations"> = {}
) =>
  apiRequest<ResultOf<"cancellations">>({
    method: HTTP_METHOD.Get,
    path: `/orders/${orderId}/cancellation-requests`,
    query,
  });

export const requestCancellation = (
  orderId: string,
  idempotencyKey: string,
  body: BodyOf<"requestCancellation">
) =>
  apiRequest<ResultOf<"requestCancellation">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/cancellation-requests`,
    idempotencyKey,
    body,
  });

export const confirmCancellation = (
  requestId: string,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"confirmCancellation">>({
    method: HTTP_METHOD.Post,
    path: `/cancellation-requests/${requestId}/confirmation`,
    idempotencyKey,
  });

export const recordNoShow = (
  mealId: string,
  idempotencyKey: string,
  body: BodyOf<"noShow">
) =>
  apiRequest<ResultOf<"noShow">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/no-show`,
    idempotencyKey,
    body,
  });

export const getSettlement = (mealId: string) =>
  apiRequest<ResultOf<"settlement">>({
    method: HTTP_METHOD.Get,
    path: `/meals/${mealId}/settlement`,
  });

export const closeSettlement = (mealId: string, idempotencyKey: string) =>
  apiRequest<ResultOf<"close">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/settlement/closure`,
    idempotencyKey,
  });
