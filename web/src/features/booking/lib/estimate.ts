import { z } from "zod";

import { MENU_MODE } from "@/constants/booking";
import type { BusinessSettings } from "@/constants/settings";
import {
  calculateMealPrice,
  daysBetween,
  holidaySurchargeFor,
  instantOf,
  isHoliday,
  toInstant,
} from "@/lib/backend/rules";
import { isTime } from "@/lib/format";
import type { MealPrice } from "@/lib/backend/types";
import { type BookingContact, type BookingMeal } from "@/lib/demoStore";
import {
  addressSchema,
  firstError,
  personNameSchema,
  phoneSchema,
} from "@/lib/validation";
import type { Dish, MenuSet, Service } from "@/models/catalog";
import { selectedMenu } from "./selectedMenu";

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

export type MealInfoField =
  | "eventType"
  | "date"
  | "startTime"
  | "endTime"
  | "address"
  | "servingTables"
  | "setupTables";

/** UC-DT-02 4e: date window, times, place, size and event type, by the field to fix. */
export function mealInfoFieldErrors(
  meal: BookingMeal,
  today: Date | null,
  settings: BusinessSettings
): Partial<Record<MealInfoField, string>> {
  const errors: Partial<Record<MealInfoField, string>> = {};
  if (!meal.eventType.trim()) errors.eventType = "Nhập loại tiệc.";
  const startsAt = toInstant(meal.date, meal.startTime);
  const endsAt = toInstant(meal.date, meal.endTime);
  const day = toInstant(meal.date, "00:00");
  if (!day) {
    errors.date = "Chọn ngày tổ chức.";
  } else if (today) {
    const daysAhead = daysBetween(instantOf(today), startsAt ?? day);
    if (daysAhead < settings.minimumAdvanceBookingDays) {
      errors.date = `Ngày tổ chức phải sau hôm nay ít nhất ${settings.minimumAdvanceBookingDays} ngày.`;
    } else if (daysAhead > settings.maximumAdvanceBookingDays) {
      errors.date = `Chỉ nhận đặt trước tối đa ${settings.maximumAdvanceBookingDays} ngày.`;
    }
  }
  if (!isTime(meal.startTime)) {
    errors.startTime = "Nhập giờ bắt đầu dạng giờ:phút, ví dụ 17:30.";
  }
  if (!isTime(meal.endTime)) {
    errors.endTime = "Nhập giờ kết thúc dạng giờ:phút, ví dụ 20:30.";
  } else if (startsAt && endsAt && Date.parse(endsAt) <= Date.parse(startsAt)) {
    errors.endTime = "Giờ kết thúc phải sau giờ bắt đầu.";
  }
  const addressError = firstError(addressSchema, meal.address);
  if (addressError) errors.address = addressError;
  if (
    !Number.isInteger(meal.servingTables) ||
    meal.servingTables < settings.minimumServingTables
  ) {
    errors.servingTables = `Cần ít nhất ${settings.minimumServingTables} bàn ăn.`;
  }
  if (
    !Number.isInteger(meal.setupTables) ||
    meal.setupTables < 0 ||
    meal.setupTables > meal.servingTables
  ) {
    errors.setupTables = "Số bàn bố trí không vượt số bàn ăn.";
  }
  return errors;
}

export const mealInfoErrors = (
  meal: BookingMeal,
  today: Date | null,
  settings: BusinessSettings
): string[] => Object.values(mealInfoFieldErrors(meal, today, settings));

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
  const selection = selectedMenu(meal.dishIds, catalog.dishes, meal.dishNames);
  const stopped = selection.filter((item) => item.unavailable);
  const errors = stopped.length
    ? [
        `${stopped.map((dish) => dish.label).join(", ")}. Hãy bỏ các món này và chọn món khác.`,
      ]
    : [];
  if (!selection.length) {
    errors.push("Chọn ít nhất một món.");
  }
  return errors;
}

/** TS01: fewer dishes than recommended only warns, the order can still be sent. */
export function mealMenuWarnings(
  meal: BookingMeal,
  settings: Pick<BusinessSettings, "recommendedDishCount">
): string[] {
  return meal.mode === MENU_MODE.Custom &&
    meal.dishIds.length > 0 &&
    meal.dishIds.length < settings.recommendedDishCount
    ? [
        `Nên chọn từ ${settings.recommendedDishCount} món trở lên, bạn đang có ${meal.dishIds.length} món. Chúng tôi sẽ tư vấn thêm.`,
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
  today: Date | null,
  settings: BusinessSettings
): MealEstimate {
  const errors = [
    ...mealInfoErrors(meal, today, settings),
    ...mealMenuErrors(meal, catalog),
  ];
  const warnings = mealMenuWarnings(meal, settings);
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
          settings,
        }),
  };
}
