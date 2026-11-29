import { z } from "zod";

import { MENU_MODE } from "@/constants/booking";
import { BUSINESS_SETTINGS as TS } from "@/constants/settings";
import {
  calculateMealPrice,
  daysBetween,
  holidaySurchargeFor,
  instantOf,
  isHoliday,
  toInstant,
} from "@/lib/backend/rules";
import type { MealPrice } from "@/lib/backend/types";
import { type BookingContact, type BookingMeal } from "@/lib/demoStore";
import {
  addressSchema,
  firstError,
  personNameSchema,
  phoneSchema,
} from "@/lib/validation";
import type { Dish, MenuSet, Service } from "@/models/catalog";

/** What the customer can pick right now, as managed in the admin catalog. */
export type BookingCatalog = {
  dishes: readonly (Dish & { active?: boolean })[];
  menuSets: readonly MenuSet[];
  services: readonly Service[];
};

export type MealEstimate = {
  errors: string[];
  warnings: string[];
  price: MealPrice | null;
  isHoliday: boolean;
};

export { isHoliday };

/** UC-DT-02 4e: date window, times, place, size and event type. */
export function mealInfoErrors(
  meal: BookingMeal,
  today: Date | null
): string[] {
  const errors: string[] = [];
  if (!meal.eventType.trim()) errors.push("Nhập loại tiệc.");
  const startsAt = toInstant(meal.date, meal.startTime);
  const endsAt = toInstant(meal.date, meal.endTime);
  if (!startsAt) {
    errors.push("Chọn ngày và giờ bắt đầu.");
  } else if (today) {
    const daysAhead = daysBetween(instantOf(today), startsAt);
    if (daysAhead < TS.minimumAdvanceBookingDays) {
      errors.push(
        `Ngày tổ chức phải sau hôm nay ít nhất ${TS.minimumAdvanceBookingDays} ngày.`
      );
    } else if (daysAhead > TS.maximumAdvanceBookingDays) {
      errors.push(
        `Chỉ nhận đặt trước tối đa ${TS.maximumAdvanceBookingDays} ngày.`
      );
    }
  }
  if (!endsAt || (startsAt && Date.parse(endsAt) <= Date.parse(startsAt))) {
    errors.push("Giờ kết thúc phải sau giờ bắt đầu.");
  }
  const addressError = firstError(addressSchema, meal.address);
  if (addressError) errors.push(addressError);
  if (
    !Number.isInteger(meal.servingTables) ||
    meal.servingTables < TS.minimumServingTables
  ) {
    errors.push(`Cần ít nhất ${TS.minimumServingTables} bàn ăn.`);
  }
  if (
    !Number.isInteger(meal.setupTables) ||
    meal.setupTables < 1 ||
    meal.setupTables > meal.servingTables
  ) {
    errors.push("Số bàn bố trí từ 1 đến số bàn ăn.");
  }
  return errors;
}

const selectedDishes = (meal: BookingMeal, catalog: BookingCatalog) => {
  const ids =
    meal.mode === MENU_MODE.Set
      ? (catalog.menuSets.find((set) => set.id === meal.setId)?.dishIds ?? [])
      : meal.dishIds;
  return catalog.dishes.filter((dish) => ids.includes(dish.id));
};

/** UC-DT-01 3e: an empty menu or a stopped dish or set blocks the meal. */
export function mealMenuErrors(
  meal: BookingMeal,
  catalog: BookingCatalog
): string[] {
  if (meal.mode === MENU_MODE.Set) {
    const set = catalog.menuSets.find((item) => item.id === meal.setId);
    if (!set) return ["Chọn một set thực đơn."];
    return set.active === false
      ? [`${set.name} đang tạm ngưng, hãy chọn set khác.`]
      : [];
  }
  const stopped = catalog.dishes.filter(
    (dish) => meal.dishIds.includes(dish.id) && dish.active === false
  );
  const errors = stopped.length
    ? [
        `Món tạm ngưng: ${stopped.map((dish) => dish.name).join(", ")}. Hãy bỏ các món này và chọn món khác.`,
      ]
    : [];
  if (meal.dishIds.length - stopped.length === 0) {
    errors.push("Chọn ít nhất một món.");
  }
  return errors;
}

/** TS01: fewer dishes than recommended only warns, the order can still be sent. */
export function mealMenuWarnings(meal: BookingMeal): string[] {
  return meal.mode === MENU_MODE.Custom &&
    meal.dishIds.length > 0 &&
    meal.dishIds.length < TS.recommendedDishCount
    ? [
        `Nên chọn từ ${TS.recommendedDishCount} món trở lên, bạn đang có ${meal.dishIds.length} món. Chúng tôi sẽ tư vấn thêm.`,
      ]
    : [];
}

export const bookingContactSchema = z.object({
  name: personNameSchema,
  phone: phoneSchema,
  note: z.string(),
});

export function contactErrors(contact: BookingContact) {
  return {
    name: firstError(personNameSchema, contact.name),
    phone: firstError(phoneSchema, contact.phone),
  };
}

/** Preview of UC-DT-01 step 3; delivery is added once the site is surveyed. */
export function estimateMeal(
  meal: BookingMeal,
  catalog: BookingCatalog,
  today: Date | null
): MealEstimate {
  const errors = [
    ...mealInfoErrors(meal, today),
    ...mealMenuErrors(meal, catalog),
  ];
  const warnings = mealMenuWarnings(meal);
  const dishes = selectedDishes(meal, catalog).map((dish) => ({
    unitPrice: dish.price,
  }));
  const services = meal.services.flatMap((line) => {
    const service = catalog.services.find((item) => item.id === line.serviceId);
    return service
      ? [{ unitPrice: service.price, quantity: line.quantity }]
      : [];
  });
  const dishAmount =
    dishes.reduce((sum, dish) => sum + dish.unitPrice, 0) * meal.servingTables;
  return {
    errors,
    warnings,
    isHoliday: isHoliday(meal.date),
    price: errors.length
      ? null
      : calculateMealPrice({
          dishes,
          servingTables: meal.servingTables,
          services,
          distanceKm: null,
          surcharge: holidaySurchargeFor(meal.date, dishAmount),
        }),
  };
}

export const MINIMUM_DEPOSIT_RATE = TS.minimumDepositRate;
