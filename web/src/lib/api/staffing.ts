import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-NS-01..02, UC-VH-01: staff profiles, meal assignments and meal progress.

export const listStaff = (query: QueryOf<"staff"> = {}) =>
  apiRequest<ResultOf<"staff">>({
    method: HTTP_METHOD.Get,
    path: "/staff",
    query,
  });

export const getStaff = (staffId: string) =>
  apiRequest<ResultOf<"staffDetail">>({
    method: HTTP_METHOD.Get,
    path: `/staff/${staffId}`,
  });

export const createStaff = (body: BodyOf<"createStaff">) =>
  apiRequest<ResultOf<"createStaff">>({
    method: HTTP_METHOD.Post,
    path: "/staff",
    body,
  });

export const updateStaff = (staffId: string, body: BodyOf<"updateStaff">) =>
  apiRequest<ResultOf<"updateStaff">>({
    method: HTTP_METHOD.Put,
    path: `/staff/${staffId}`,
    body,
  });

export const listStaffAssignments = (query: QueryOf<"assignments">) =>
  apiRequest<ResultOf<"assignments">>({
    method: HTTP_METHOD.Get,
    path: "/staff-assignments",
    query,
  });

export const assignStaff = (
  mealId: string,
  body: BodyOf<"assign">,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"assign">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/staff-assignments`,
    body,
    idempotencyKey,
  });

export const updateStaffAssignment = (
  assignmentId: string,
  body: BodyOf<"updateAssignment">
) =>
  apiRequest<ResultOf<"updateAssignment">>({
    method: HTTP_METHOD.Put,
    path: `/staff-assignments/${assignmentId}`,
    body,
  });

export const removeStaffAssignment = (assignmentId: string) =>
  apiRequest<ResultOf<"removeAssignment">>({
    method: HTTP_METHOD.Delete,
    path: `/staff-assignments/${assignmentId}`,
  });

export const recordMealProgress = (
  mealId: string,
  body: BodyOf<"progress">,
  idempotencyKey: string
) =>
  apiRequest<ResultOf<"progress">>({
    method: HTTP_METHOD.Post,
    path: `/meals/${mealId}/progress`,
    body,
    idempotencyKey,
  });
