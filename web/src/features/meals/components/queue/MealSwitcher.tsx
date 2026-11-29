"use client";

import { useRouter } from "next/navigation";

import { Select } from "@/components/ui/Select";
import { MEAL_STATUS_META } from "@/constants/labels";
import { hasAnyRole, ROLE, type Role } from "@/constants/roles";
import { ROUTES } from "@/constants/routes";
import { MEAL_STATUS, type MealStatus } from "@/constants/statuses";
import { formatInstantDate } from "@/lib/backend/rules";

import { useOperationMeals } from "../../lib/operationMeals";

/** Opens the tab matching the meal stage and the viewer's role. */
function tabForMeal(status: MealStatus, roles: Role[]) {
  const storekeeper = hasAnyRole(roles, [ROLE.Storekeeper]);
  if (
    storekeeper &&
    (status === MEAL_STATUS.AwaitingCount || status === MEAL_STATUS.Cancelled)
  )
    return "count";
  if (storekeeper && status === MEAL_STATUS.Preparing) return "issue";
  if (status === MEAL_STATUS.Confirmed && hasAnyRole(roles, [ROLE.HrManager]))
    return "staffing";
  return hasAnyRole(roles, [ROLE.Consultant, ROLE.Storekeeper])
    ? "progress"
    : "staffing";
}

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
        router.push(
          meal
            ? `${ROUTES.workspaceMeal(id)}?tab=${tabForMeal(meal.status, roles)}`
            : ROUTES.workspaceMeal(id)
        );
      }}
    />
  );
}
