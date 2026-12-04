import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, ResultOf } from "./operations";

// UC-DM-07: public booking policy and the manager's business settings.

export const getBookingPolicy = () =>
  apiRequest<ResultOf<"policy">>({
    method: HTTP_METHOD.Get,
    path: "/booking-policy",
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
