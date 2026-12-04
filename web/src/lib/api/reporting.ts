import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-BC-01..03, UC-CS-01: dashboard, reports and post-meal reviews.

export const getDashboard = (query: QueryOf<"dashboard">) =>
  apiRequest<ResultOf<"dashboard">>({
    method: HTTP_METHOD.Get,
    path: "/dashboard",
    query,
  });

export const listDashboardItems = (query: QueryOf<"dashboardItems">) =>
  apiRequest<ResultOf<"dashboardItems">>({
    method: HTTP_METHOD.Get,
    path: "/dashboard/items",
    query,
  });

export const getRevenueReport = (query: QueryOf<"revenue">) =>
  apiRequest<ResultOf<"revenue">>({
    method: HTTP_METHOD.Get,
    path: "/reports/revenue",
    query,
  });

export const getFoodCostReport = (query: QueryOf<"foodCost">) =>
  apiRequest<ResultOf<"foodCost">>({
    method: HTTP_METHOD.Get,
    path: "/reports/food-cost",
    query,
  });

export const getBookingStatistics = (query: QueryOf<"bookingStatistics">) =>
  apiRequest<ResultOf<"bookingStatistics">>({
    method: HTTP_METHOD.Get,
    path: "/reports/bookings",
    query,
  });

export const getEquipmentReport = (query: QueryOf<"equipment">) =>
  apiRequest<ResultOf<"equipment">>({
    method: HTTP_METHOD.Get,
    path: "/reports/equipment",
    query,
  });

export const submitMealReview = (
  mealId: string,
  body: BodyOf<"review">,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"review">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/review`,
    body,
    idempotencyKey,
  });

export const getMealReview = (mealId: string) =>
  apiRequest<ResultOf<"reviewDetail">>({
    method: HTTP_METHOD.Get,
    path: `/meals/${mealId}/review`,
  });

export const listReviews = (query: QueryOf<"reviews">) =>
  apiRequest<ResultOf<"reviews">>({
    method: HTTP_METHOD.Get,
    path: "/reviews",
    query,
  });
