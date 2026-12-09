import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-DM-05, UC-KHO-05..08: equipment catalog, stock, purchases and damage handling.
// Meal issue and return counts belong to the meals feature and are not wrapped here yet.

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
