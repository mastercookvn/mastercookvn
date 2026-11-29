"use client";

import { CONTRACT_STATUS, MEAL_STATUS } from "@/constants/statuses";
import { awaitsCount, contractOfMeal } from "@/lib/backend/selectors";
import type { Meal } from "@/lib/backend/types";
import { useDemoState, type DemoState } from "@/lib/demoStore";

const OPERATING: readonly string[] = [
  MEAL_STATUS.Confirmed,
  MEAL_STATUS.Preparing,
  MEAL_STATUS.Serving,
  MEAL_STATUS.AwaitingCount,
  MEAL_STATUS.AwaitingSettlement,
  MEAL_STATUS.Completed,
];

/** Meals of active or finished contracts, plus cancelled ones whose issued equipment awaits a count. */
export function operationMeals(state: DemoState): Meal[] {
  return state.meals
    .filter((meal) => {
      const contract = contractOfMeal(state, meal);
      if (!contract) return false;
      if (meal.status === MEAL_STATUS.Cancelled) {
        return awaitsCount(state, meal.id);
      }
      return (
        OPERATING.includes(meal.status) &&
        contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit
      );
    })
    .sort((a, b) => Date.parse(a.startsAt) - Date.parse(b.startsAt));
}

export function useOperationMeals() {
  return operationMeals(useDemoState((state) => state));
}

export function useOperationMeal(id: string) {
  const state = useDemoState((current) => current);
  return {
    state,
    meal: operationMeals(state).find((meal) => meal.id === id) ?? null,
  };
}
