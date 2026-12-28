import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, ResultOf } from "./operations";

// UC-DM-07: public booking policy and the manager's business settings.

export const getBookingPolicy = () =>
  apiRequest<ResultOf<"policy">>({
    method: HTTP_METHOD.Get,
    path: "/booking-policy",
  });

export const getOperationalPolicy = () =>
  apiRequest<ResultOf<"operationalPolicy">>({
    method: HTTP_METHOD.Get,
    path: "/operational-policy",
  });

export const getBusinessSettings = () =>
  apiRequest<ResultOf<"settings">>({
    method: HTTP_METHOD.Get,
    path: "/business-settings",
  });

export const updateBusinessSettings = (body: BodyOf<"update">) =>
  apiRequest<ResultOf<"update">>({
    method: HTTP_METHOD.Put,
    path: "/business-settings",
    body,
  });

export const acceptFoodCostSuggestion = (
  month: string,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"acceptFoodCostSuggestion">>({
    method: HTTP_METHOD.Post,
    path: `/business-settings/food-cost-acceptances/${month}`,
    idempotencyKey,
  });

export const getFoodCostAcceptance = (acceptanceId: string) =>
  apiRequest<ResultOf<"foodCostAcceptance">>({
    method: HTTP_METHOD.Get,
    path: `/business-settings/food-cost-acceptances/${acceptanceId}`,
  });
