import { hasAnyRole, ROLE, type Role } from "@/constants/roles";
import { ROUTES } from "@/constants/routes";
import { MEAL_STATUS, type MealStatus } from "@/constants/statuses";
import type { Meal } from "@/lib/backend/types";

/** The tab matching the meal stage and the viewer's role. */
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

export const mealHref = (meal: Pick<Meal, "id" | "status">, roles: Role[]) =>
  `${ROUTES.workspaceMeal(meal.id)}?tab=${tabForMeal(meal.status, roles)}`;
