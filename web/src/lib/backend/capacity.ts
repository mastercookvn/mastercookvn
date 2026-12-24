// What the API's availability check returns, and the staffing figures screens show per meal.
import type { BusinessSettings } from "@/constants/settings";
import type { StaffPosition } from "@/constants/staffing";

import { addHours, suggestedStaff } from "./rules";
import type { Meal } from "./types";

export type CapacityMeal = Pick<
  Meal,
  | "id"
  | "startsAt"
  | "endsAt"
  | "equipmentStartsAt"
  | "equipmentEndsAt"
  | "servingTables"
  | "setupTables"
  | "plannedStaffByPosition"
>;

export type EquipmentCapacityRow = {
  mealId: string;
  name: string;
  needed: number;
  usable: number;
  held: number;
  available: number;
  shortage: number;
  belowMinimum: boolean;
};

export type StaffCapacityRow = {
  mealId: string;
  position: StaffPosition;
  suggested: number;
  planned: number;
  available: number;
  shortage: number;
};

/** BR12: expected staff are needed from TS18 before the start until the end. */
export const staffWindow = (
  meal: Pick<Meal, "startsAt" | "endsAt">,
  settings: Pick<BusinessSettings, "staffArrivalBeforeHours">
) => ({
  startsAt: addHours(meal.startsAt, -settings.staffArrivalBeforeHours),
  endsAt: meal.endsAt,
});

export const plannedStaff = (
  meal: CapacityMeal,
  settings: BusinessSettings
) => ({
  ...suggestedStaff(meal, settings),
  ...meal.plannedStaffByPosition,
});
