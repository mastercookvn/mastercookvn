"use client";

import { useNow } from "@/hooks/useNow";
import { checkCapacity } from "@/lib/backend/capacity";
import { instantOf } from "@/lib/backend/rules";
import { useDemoState } from "@/lib/demoStore";

import type { WorkspaceOrder } from "./useOrders";

/** UC-DT-05 preconditions: every meal surveyed, then UC-DT-04 for the whole order. */
export function useAcceptanceChecks(order: WorkspaceOrder) {
  const state = useDemoState((current) => current);
  const now = useNow();
  const meals = order.mealDetails;
  const surveyed = meals.filter(
    (meal) => meal.survey && meal.equipmentStartsAt
  ).length;
  const capacity = checkCapacity(
    state,
    meals,
    instantOf(now === null ? new Date() : new Date(now))
  );
  const farthest = Math.max(
    0,
    ...meals.map((meal) => meal.survey?.distanceKm ?? 0)
  );

  return {
    mealCount: meals.length,
    surveyed,
    farthest,
    capacity,
    equipmentShort: capacity.equipment.some((row) => row.short),
    staffShort: capacity.staff.some((row) => row.short),
  };
}
