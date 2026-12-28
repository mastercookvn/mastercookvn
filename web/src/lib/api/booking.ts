import type { MealPrice } from "@/lib/backend/types";

import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";
import type { components } from "./schema";

// UC-DT-01..06: estimates, orders, meals, surveys, resource plans and acceptance.

export const estimatePrice = (body: BodyOf<"estimate">, signal?: AbortSignal) =>
  apiRequest<ResultOf<"estimate">>({
    method: HTTP_METHOD.Post,
    path: "/estimates",
    body,
    signal,
    reportError: false,
  });

export const toMealPrice = (
  price: components["schemas"]["PriceBreakdown"] | undefined
): MealPrice => ({
  dishAmount: price?.dishAmount ?? 0,
  serviceAmount: price?.serviceAmount ?? 0,
  deliveryFee: price?.deliveryFee ?? 0,
  surcharge: price?.surcharge ?? 0,
  taxRate: price?.taxRate ?? 0,
  taxAmount: price?.taxAmount ?? 0,
  roundingDifference: price?.roundingDifference ?? 0,
  total: price?.total ?? 0,
});

export const createOrder = (
  body: BodyOf<"createOrder">,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"createOrder">>({
    method: HTTP_METHOD.Post,
    path: "/orders",
    body,
    idempotencyKey,
  });

export const createOrderOnBehalf = (
  body: BodyOf<"createOnBehalf">,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"createOnBehalf">>({
    method: HTTP_METHOD.Post,
    path: "/orders/on-behalf",
    body,
    idempotencyKey,
  });

export const listOrders = (query: QueryOf<"orders"> = {}) =>
  apiRequest<ResultOf<"orders">>({
    method: HTTP_METHOD.Get,
    path: "/orders",
    query,
  });

export const getOrder = (orderId: string) =>
  apiRequest<ResultOf<"order">>({
    method: HTTP_METHOD.Get,
    path: `/orders/${orderId}`,
  });

export const listMeals = (query: QueryOf<"meals">) =>
  apiRequest<ResultOf<"meals">>({
    method: HTTP_METHOD.Get,
    path: "/meals",
    query,
  });

export const getMeal = (mealId: string) =>
  apiRequest<ResultOf<"meal">>({
    method: HTTP_METHOD.Get,
    path: `/meals/${mealId}`,
  });

export const saveSiteSurvey = (mealId: string, body: BodyOf<"survey">) =>
  apiRequest<ResultOf<"survey">>({
    method: HTTP_METHOD.Put,
    path: `/meals/${mealId}/survey`,
    body,
  });

export const saveResourcePlan = (
  mealId: string,
  body: BodyOf<"resourcePlan">
) =>
  apiRequest<ResultOf<"resourcePlan">>({
    method: HTTP_METHOD.Put,
    path: `/meals/${mealId}/resource-plan`,
    body,
  });

export const checkAvailability = (orderId: string) =>
  apiRequest<ResultOf<"availability">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/availability-checks`,
  });

/** Accepts the whole order and issues its contract in one step. */
export const acceptOrder = (
  orderId: string,
  idempotencyKey: string,
  body: BodyOf<"accept">
) =>
  apiRequest<ResultOf<"accept">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/acceptance`,
    idempotencyKey,
    body,
  });

export const rejectOrder = (orderId: string, body: BodyOf<"reject">) =>
  apiRequest<ResultOf<"reject">>({
    method: HTTP_METHOD.Post,
    path: `/orders/${orderId}/rejection`,
    body,
  });
