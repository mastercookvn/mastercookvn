import { useEffect, useMemo, useState } from "react";

import type { BusinessSettings } from "@/constants/settings";
import { estimatePrice, toMealPrice } from "@/lib/api/booking";
import { apiErrorMessage } from "@/lib/api/error";
import type { BodyOf, ResultOf } from "@/lib/api/operations";
import type { MealPrice } from "@/lib/backend/types";
import type { BookingMeal } from "@/lib/demoStore";
import { toMealInput } from "@/lib/remote/orders";

import {
  mealInfoErrors,
  mealMenuErrors,
  type BookingCatalog,
} from "./estimate";

export type MealEstimate = {
  errors: string[];
  warnings: string[];
  price: MealPrice | null;
};

type EstimateBody = BodyOf<"estimate">;
type EstimateResult = ResultOf<"estimate">;
type SettledEstimate = {
  body: EstimateBody;
  attempt: number;
} & ({ result: EstimateResult } | { error: string });

const ESTIMATE_DEBOUNCE_MS = 300;

export function useBookingEstimate(
  meals: BookingMeal[],
  { dishes, menuSets }: BookingCatalog,
  today: Date | null,
  settings: BusinessSettings,
  enabled: boolean
) {
  const [settled, setSettled] = useState<SettledEstimate>();
  const [attempt, setAttempt] = useState(0);
  const { body, draftIndexes, errors } = useMemo(() => {
    const errors = meals.map((meal) => [
      ...mealInfoErrors(meal, today, settings),
      ...mealMenuErrors(meal, { dishes, menuSets }),
    ]);
    const draftIndexes: number[] = [];
    const inputs = meals.flatMap((meal, index) => {
      if (!enabled || !today || errors[index].length) return [];
      draftIndexes.push(index);
      return [toMealInput(meal)];
    });
    return {
      body: inputs.length ? { meals: inputs } : null,
      draftIndexes,
      errors,
    };
  }, [meals, dishes, menuSets, today, settings, enabled]);

  useEffect(() => {
    if (!body) return;
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      try {
        const result = await estimatePrice(body, controller.signal);
        if (controller.signal.aborted) return;
        const complete =
          result.total !== undefined &&
          body.meals.every((_, index) =>
            result.meals?.some(
              ({ mealIndex, price }) =>
                mealIndex === index && price?.total !== undefined
            )
          );
        if (!complete) throw new Error("Estimate response is missing prices");
        setSettled({ body, attempt, result });
      } catch (error) {
        if (!controller.signal.aborted) {
          setSettled({ body, attempt, error: apiErrorMessage(error) });
        }
      }
    }, ESTIMATE_DEBOUNCE_MS);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [body, attempt]);

  const current =
    settled?.body === body && settled.attempt === attempt ? settled : null;
  const result = current && "result" in current ? current.result : null;
  const estimates: MealEstimate[] = errors.map((mealErrors, index) => {
    const mealIndex = draftIndexes.indexOf(index);
    const price = result?.meals?.find(
      (meal) => meal.mealIndex === mealIndex
    )?.price;
    const warnings =
      result?.warnings?.flatMap((warning) =>
        warning.mealIndex === mealIndex && warning.message
          ? [warning.message]
          : []
      ) ?? [];
    return {
      errors: mealErrors,
      warnings,
      price: price ? toMealPrice(price) : null,
    };
  });

  return {
    estimates,
    total:
      draftIndexes.length === meals.length ? (result?.total ?? null) : null,
    loading: body !== null && current === null,
    error: current && "error" in current ? current.error : null,
    retry: () => setAttempt((value) => value + 1),
  };
}
