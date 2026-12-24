"use client";

import { useCallback } from "react";

import { useApiResource, RESOURCE_STATUS } from "@/hooks/useApiResource";
import { checkAvailability } from "@/lib/api/booking";
import { apiErrorMessage } from "@/lib/api/error";
import type { components } from "@/lib/api/schema";
import type {
  EquipmentCapacityRow,
  StaffCapacityRow,
} from "@/lib/backend/capacity";
import { useDemoState } from "@/lib/demoStore";
import { ORDER_STATUS } from "@/constants/statuses";

import type { WorkspaceOrder } from "./useOrders";

type AvailabilityView = components["schemas"]["AvailabilityView"];

const toRows = (view: AvailabilityView | null) => ({
  equipment: (view?.meals ?? []).flatMap((meal) =>
    (meal.equipment ?? []).map((row): EquipmentCapacityRow => ({
      mealId: meal.mealId ?? "",
      name: row.name ?? "",
      needed: row.required ?? 0,
      usable: row.usableOwned ?? 0,
      held: row.overlappingReserved ?? 0,
      available: row.available ?? 0,
      shortage: row.shortage ?? 0,
      belowMinimum: row.belowMinimum ?? false,
    }))
  ),
  staff: (view?.meals ?? []).flatMap((meal) =>
    (meal.staff ?? []).map((row): StaffCapacityRow => ({
      mealId: meal.mealId ?? "",
      position: row.position ?? "SERVER",
      suggested: row.suggested ?? 0,
      planned: row.planned ?? 0,
      available: row.available ?? 0,
      shortage: row.shortage ?? 0,
    }))
  ),
});

/** UC-DT-05 preconditions: every meal surveyed, then UC-DT-04 as the API computes it. */
export function useAcceptanceChecks(order: WorkspaceOrder) {
  const meals = order.mealDetails;
  const surveyed = meals.filter(
    (meal) => meal.survey && meal.equipmentStartsAt
  ).length;
  const pending = order.status === ORDER_STATUS.Pending;
  const ready = pending && surveyed === meals.length;
  // A saved survey changes what the check must count.
  const version = useDemoState((state) =>
    state.meals
      .filter((meal) => meal.orderId === order.order.id)
      .map((meal) => meal.survey?.recordedAt)
      .join()
  );
  const load = useCallback(
    () =>
      ready && version
        ? checkAvailability(order.order.id)
        : Promise.resolve(null),
    [ready, order.order.id, version]
  );
  const { state } = useApiResource(load);
  const view = state.status === RESOURCE_STATUS.Ready ? state.data : null;
  const capacity = toRows(view);

  return {
    mealCount: meals.length,
    surveyed,
    farthest: Math.max(0, ...meals.map((meal) => meal.survey?.distanceKm ?? 0)),
    capacity,
    checked: view !== null,
    error:
      state.status === RESOURCE_STATUS.Failed
        ? apiErrorMessage(state.error)
        : null,
    equipmentShort: capacity.equipment.some((row) => row.shortage > 0),
    staffShort: capacity.staff.some((row) => row.shortage > 0),
  };
}
