"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";

import { EmptyState } from "@/components/ui/EmptyState";
import { ROUTES } from "@/constants/routes";
import { MEAL_STATUS } from "@/constants/statuses";
import { useDemoLoaded } from "@/lib/demoStore";

import { useOperationMeals } from "../../lib/operationMeals";

/** Opens the nearest meal that still needs work. */
export function MealsIndex() {
  const router = useRouter();
  const loaded = useDemoLoaded();
  const meals = useOperationMeals();
  const first =
    meals.find((meal) => meal.status !== MEAL_STATUS.Completed) ?? meals[0];

  useEffect(() => {
    if (first) router.replace(ROUTES.workspaceMeal(first.id));
  }, [first, router]);

  return loaded && !first ? (
    <EmptyState>Chưa có bữa tiệc nào cần vận hành.</EmptyState>
  ) : null;
}
