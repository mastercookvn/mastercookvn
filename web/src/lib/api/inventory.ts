import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-KHO-01..04: ingredient purchases, monthly inventory periods and price proposals.
// The ingredient catalog and affected dishes live in catalog.ts. Months are "yyyy-MM".

export const listIngredientPurchases = (query: QueryOf<"purchases"> = {}) =>
  apiRequest<ResultOf<"purchases">>({
    method: HTTP_METHOD.Get,
    path: "/ingredient-purchases",
    query,
  });

export const getIngredientPurchase = (purchaseId: string) =>
  apiRequest<ResultOf<"purchase">>({
    method: HTTP_METHOD.Get,
    path: `/ingredient-purchases/${purchaseId}`,
  });

export const createIngredientPurchase = (
  idempotencyKey: string,
  body: BodyOf<"createPurchase">
) =>
  apiRequest<ResultOf<"createPurchase">>({
    method: HTTP_METHOD.Post,
    path: "/ingredient-purchases",
    idempotencyKey,
    body,
  });

export const updateIngredientPurchase = (
  purchaseId: string,
  body: BodyOf<"updatePurchase">
) =>
  apiRequest<ResultOf<"updatePurchase">>({
    method: HTTP_METHOD.Put,
    path: `/ingredient-purchases/${purchaseId}`,
    body,
  });

export const listInventoryPeriods = (query: QueryOf<"periods"> = {}) =>
  apiRequest<ResultOf<"periods">>({
    method: HTTP_METHOD.Get,
    path: "/inventory-periods",
    query,
  });

export const getInventoryPeriod = (month: string) =>
  apiRequest<ResultOf<"period">>({
    method: HTTP_METHOD.Get,
    path: `/inventory-periods/${month}`,
  });

export const listInventoryLines = (
  month: string,
  query: QueryOf<"inventoryLines"> = {}
) =>
  apiRequest<ResultOf<"inventoryLines">>({
    method: HTTP_METHOD.Get,
    path: `/inventory-periods/${month}/lines`,
    query,
  });

export const setOpeningStock = (month: string, body: BodyOf<"opening">) =>
  apiRequest<ResultOf<"opening">>({
    method: HTTP_METHOD.Put,
    path: `/inventory-periods/${month}/opening-stock`,
    body,
  });

export const saveInventoryCount = (month: string, body: BodyOf<"count">) =>
  apiRequest<ResultOf<"count">>({
    method: HTTP_METHOD.Put,
    path: `/inventory-periods/${month}/count`,
    body,
  });

export const closeInventoryPeriod = (month: string, idempotencyKey: string) =>
  apiRequest<ResultOf<"close_1">>({
    method: HTTP_METHOD.Post,
    path: `/inventory-periods/${month}/closure`,
    idempotencyKey,
  });

export const returnInventoryCount = (
  month: string,
  body: BodyOf<"returnToCount">
) =>
  apiRequest<ResultOf<"returnToCount">>({
    method: HTTP_METHOD.Post,
    path: `/inventory-periods/${month}/count-return`,
    body,
  });

export const reopenInventoryPeriod = (
  month: string,
  idempotencyKey: string,
  body: BodyOf<"reopen">
) =>
  apiRequest<ResultOf<"reopen">>({
    method: HTTP_METHOD.Post,
    path: `/inventory-periods/${month}/reopening`,
    idempotencyKey,
    body,
  });

export const getTargetFoodCostSuggestion = (month: string) =>
  apiRequest<ResultOf<"targetFoodCostSuggestion">>({
    method: HTTP_METHOD.Get,
    path: `/inventory-periods/${month}/target-food-cost-suggestion`,
  });

export const listPriceProposalBatches = (query: QueryOf<"batches"> = {}) =>
  apiRequest<ResultOf<"batches">>({
    method: HTTP_METHOD.Get,
    path: "/price-proposal-batches",
    query,
  });

export const ensureCurrentPriceProposalBatch = () =>
  apiRequest<ResultOf<"ensureCurrent">>({
    method: HTTP_METHOD.Post,
    path: "/price-proposal-batches/current",
  });

export const getPriceProposalBatch = (batchId: string) =>
  apiRequest<ResultOf<"batch">>({
    method: HTTP_METHOD.Get,
    path: `/price-proposal-batches/${batchId}`,
  });

export const listPriceProposalLines = (
  batchId: string,
  query: QueryOf<"proposalLines"> = {}
) =>
  apiRequest<ResultOf<"proposalLines">>({
    method: HTTP_METHOD.Get,
    path: `/price-proposal-batches/${batchId}/lines`,
    query,
  });

export const decidePriceProposal = (
  lineId: string,
  idempotencyKey: string,
  body: BodyOf<"decision">
) =>
  apiRequest<ResultOf<"decision">>({
    method: HTTP_METHOD.Post,
    path: `/price-proposal-lines/${lineId}/decision`,
    idempotencyKey,
    body,
  });
