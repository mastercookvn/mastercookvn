import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-DM-05, UC-KHO-05..08: equipment catalog, stock, purchases, damage handling,
// meal issue slips and return counts.

export const listEquipmentTypes = (query: QueryOf<"types"> = {}) =>
  apiRequest<ResultOf<"types">>({
    method: HTTP_METHOD.Get,
    path: "/equipment-types",
    query,
  });

export const createEquipmentType = (body: BodyOf<"createType">) =>
  apiRequest<ResultOf<"createType">>({
    method: HTTP_METHOD.Post,
    path: "/equipment-types",
    body,
  });

export const updateEquipmentType = (
  equipmentTypeId: string,
  body: BodyOf<"updateType">
) =>
  apiRequest<ResultOf<"updateType">>({
    method: HTTP_METHOD.Put,
    path: `/equipment-types/${equipmentTypeId}`,
    body,
  });

export const listEquipmentStock = (query: QueryOf<"stock"> = {}) =>
  apiRequest<ResultOf<"stock">>({
    method: HTTP_METHOD.Get,
    path: "/equipment-stock",
    query,
  });

export const listEquipmentPurchases = (query: QueryOf<"purchases_1"> = {}) =>
  apiRequest<ResultOf<"purchases_1">>({
    method: HTTP_METHOD.Get,
    path: "/equipment-purchases",
    query,
  });

export const createEquipmentPurchase = (
  idempotencyKey: string,
  body: BodyOf<"purchase_1">
) =>
  apiRequest<ResultOf<"purchase_1">>({
    method: HTTP_METHOD.Post,
    path: "/equipment-purchases",
    idempotencyKey,
    body,
  });

export const getEquipmentPurchase = (purchaseId: string) =>
  apiRequest<ResultOf<"purchaseDetail">>({
    method: HTTP_METHOD.Get,
    path: `/equipment-purchases/${purchaseId}`,
  });

export const listEquipmentDamageHandlings = (
  equipmentTypeId: string,
  query: QueryOf<"damageHistory"> = {}
) =>
  apiRequest<ResultOf<"damageHistory">>({
    method: HTTP_METHOD.Get,
    path: `/equipment-types/${equipmentTypeId}/damage-handlings`,
    query,
  });

export const listEquipmentIssues = (query: QueryOf<"issues"> = {}) =>
  apiRequest<ResultOf<"issues">>({
    method: HTTP_METHOD.Get,
    path: "/equipment-issues",
    query,
  });

export const getMealEquipmentIssue = (mealId: string) =>
  apiRequest<ResultOf<"issueDetail">>({
    method: HTTP_METHOD.Get,
    path: `/meals/${mealId}/equipment-issue`,
  });

export const getMealEquipmentIssuePlan = (mealId: string) =>
  apiRequest<ResultOf<"issuePlan">>({
    method: HTTP_METHOD.Get,
    path: `/meals/${mealId}/equipment-issue-plan`,
  });

export const saveEquipmentIssueDraft = (
  mealId: string,
  body: BodyOf<"draft">
) =>
  apiRequest<ResultOf<"draft">>({
    method: HTTP_METHOD.Put,
    path: `/meals/${mealId}/equipment-issue`,
    body,
  });

export const confirmEquipmentIssue = (
  issueId: string,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"issue_1">>({
    method: HTTP_METHOD.Post,
    path: `/equipment-issues/${issueId}/confirmation`,
    idempotencyKey,
  });

export const cancelEquipmentIssueDraft = (
  issueId: string,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"cancelDraft">>({
    method: HTTP_METHOD.Post,
    path: `/equipment-issues/${issueId}/cancellation`,
    idempotencyKey,
  });

export const getEquipmentCount = (issueId: string) =>
  apiRequest<ResultOf<"countDetail">>({
    method: HTTP_METHOD.Get,
    path: `/equipment-issues/${issueId}/count`,
  });

export const saveEquipmentCount = (
  issueId: string,
  idempotencyKey: string,
  body: BodyOf<"count_1">
) =>
  apiRequest<ResultOf<"count_1">>({
    method: HTTP_METHOD.Put,
    path: `/equipment-issues/${issueId}/count`,
    idempotencyKey,
    body,
  });

export const handleEquipmentDamage = (
  equipmentTypeId: string,
  idempotencyKey: string,
  body: BodyOf<"handleDamage">
) =>
  apiRequest<ResultOf<"handleDamage">>({
    method: HTTP_METHOD.Post,
    path: `/equipment-types/${equipmentTypeId}/damage-handlings`,
    idempotencyKey,
    body,
  });
