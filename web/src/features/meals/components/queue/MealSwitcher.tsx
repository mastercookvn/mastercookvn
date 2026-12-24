"use client";

import { useRouter } from "next/navigation";

import { Select } from "@/components/ui/Select";
import { MEAL_STATUS_META } from "@/constants/labels";
import type { Role } from "@/constants/roles";
import { formatInstantDate } from "@/lib/backend/rules";

import { mealHref } from "../../lib/mealTab";
import { useOperationMeals } from "../../lib/operationMeals";

/** Moves to another meal without going back to the list. */
export function MealSwitcher({
  currentId,
  roles,
}: {
  currentId: string;
  roles: Role[];
}) {
  const router = useRouter();
  const meals = useOperationMeals();

  return (
    <Select
      aria-label="Chọn bữa"
      className="meal-switcher"
      value={currentId}
      options={meals.map((meal) => ({
        value: meal.id,
        label: `${formatInstantDate(meal.startsAt)} · ${meal.name || meal.eventType} · ${MEAL_STATUS_META[meal.status].label}`,
      }))}
      onValueChange={(id) => {
        const meal = meals.find((item) => item.id === id);
        if (meal) router.push(mealHref(meal, roles));
      }}
    />
  );
}
