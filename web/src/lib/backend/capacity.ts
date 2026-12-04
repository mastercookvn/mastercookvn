// UC-DT-04 and docs/src/business/booking/service-capacity.md.
import type { BusinessSettings } from "@/constants/settings";
import {
  STAFF_POSITION_LABEL,
  STAFF_POSITIONS,
  type StaffPosition,
} from "@/constants/staffing";
import {
  CONTRACT_STATUS,
  MEAL_STATUS,
  RESERVATION_STATUS,
} from "@/constants/statuses";
import type { DemoState } from "@/lib/demoStore";

import { addHours, equipmentDemand, overlaps, suggestedStaff } from "./rules";
import type { Instant, Meal } from "./types";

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
  unit: string;
  needed: number;
  usable: number;
  held: number;
  available: number;
  short: boolean;
  belowMinimum: boolean;
};

export type StaffCapacityRow = {
  mealId: string;
  position: StaffPosition;
  needed: number;
  active: number;
  held: number;
  short: boolean;
};

const equipmentWindow = (meal: CapacityMeal) => ({
  startsAt: meal.equipmentStartsAt ?? meal.startsAt,
  endsAt: meal.equipmentEndsAt ?? meal.endsAt,
});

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

/** Reservations that still take capacity: confirmed, or temporary and not expired. */
export const isLiveReservation = (
  reservation: DemoState["reservations"][number],
  now: Instant
) =>
  reservation.status === RESERVATION_STATUS.Confirmed ||
  (reservation.status === RESERVATION_STATUS.Temporary &&
    reservation.temporaryExpiresAt !== null &&
    Date.parse(reservation.temporaryExpiresAt) > Date.parse(now));

/** Meals whose expected staff already hold capacity. */
function holdingMeals(state: DemoState, now: Instant, ignore: Set<string>) {
  const liveMealIds = new Set(
    state.reservations
      .filter((reservation) => isLiveReservation(reservation, now))
      .map((reservation) => reservation.mealId)
  );
  const activeContractOrders = new Set(
    state.contracts
      .filter(
        (contract) =>
          contract.status === CONTRACT_STATUS.Active ||
          contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit
      )
      .map((contract) => contract.orderId)
  );
  return state.meals.filter(
    (meal) =>
      !ignore.has(meal.id) &&
      meal.status !== MEAL_STATUS.Cancelled &&
      meal.status !== MEAL_STATUS.Completed &&
      (liveMealIds.has(meal.id) || activeContractOrders.has(meal.orderId))
  );
}

/** Checks the given meals together against everything already held (UC-DT-04). */
export function checkCapacity(
  state: DemoState,
  meals: readonly CapacityMeal[],
  now: Instant,
  manualQuantities: Record<string, Record<string, number>> = {}
) {
  const settings = state.businessSettings.values;
  const ignore = new Set(meals.map((meal) => meal.id));
  const reservations = state.reservations.filter(
    (reservation) =>
      !ignore.has(reservation.mealId) && isLiveReservation(reservation, now)
  );

  const equipment: EquipmentCapacityRow[] = meals.flatMap((meal, index) =>
    state.equipment
      .map((item) => {
        const needed = equipmentDemand(
          item,
          meal,
          settings,
          manualQuantities[meal.id]?.[item.name] ?? 0
        );
        const window = equipmentWindow(meal);
        const heldElsewhere = reservations
          .filter(
            (reservation) =>
              reservation.equipmentName === item.name &&
              overlaps(reservation, window)
          )
          .reduce((sum, reservation) => sum + reservation.quantity, 0);
        const heldInBatch = meals
          .slice(0, index)
          .filter((other) => overlaps(equipmentWindow(other), window))
          .reduce(
            (sum, other) =>
              sum +
              equipmentDemand(
                item,
                other,
                settings,
                manualQuantities[other.id]?.[item.name] ?? 0
              ),
            0
          );
        const usable = item.owned - item.damaged;
        const held = heldElsewhere + heldInBatch;
        return {
          mealId: meal.id,
          name: item.name,
          unit: item.unit,
          needed,
          usable,
          held,
          available: usable - held,
          short: needed > usable - held,
          belowMinimum: item.ready < item.minimum,
        };
      })
      .filter((row) => row.needed > 0)
  );

  const holding = holdingMeals(state, now, ignore);
  const staff: StaffCapacityRow[] = meals.flatMap((meal, index) => {
    const window = staffWindow(meal, settings);
    const demand = plannedStaff(meal, settings);
    const overlapping = [...holding, ...meals.slice(0, index)].filter((other) =>
      overlaps(staffWindow(other, settings), window)
    );
    return STAFF_POSITIONS.filter((position) => demand[position] > 0).map(
      (position) => {
        const active = state.staff.filter(
          (member) => member.active && member.position === position
        ).length;
        const held = overlapping.reduce(
          (sum, other) => sum + plannedStaff(other, settings)[position],
          0
        );
        return {
          mealId: meal.id,
          position,
          needed: demand[position],
          active,
          held,
          short: demand[position] > active - held,
        };
      }
    );
  });

  const shortages = [
    ...equipment
      .filter((row) => row.short)
      .map(
        (row) =>
          `Thiếu ${row.needed - Math.max(row.available, 0)} ${row.unit} ${row.name.toLowerCase()}`
      ),
    ...staff
      .filter((row) => row.short)
      .map(
        (row) =>
          `Thiếu ${row.needed - Math.max(row.active - row.held, 0)} ${STAFF_POSITION_LABEL[row.position].toLowerCase()}`
      ),
  ];

  return { equipment, staff, shortages };
}
