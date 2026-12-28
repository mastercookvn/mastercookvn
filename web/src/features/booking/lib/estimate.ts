import { z } from "zod";

import { MENU_MODE } from "@/constants/booking";
import type { BusinessSettings } from "@/constants/settings";
import { daysBetween, instantOf, toInstant } from "@/lib/backend/rules";
import { isTime } from "@/lib/format";
import { type BookingContact, type BookingMeal } from "@/lib/demoStore";
import {
  addressSchema,
  firstError,
  personNameSchema,
  phoneSchema,
} from "@/lib/validation";
import type { Dish, MenuSet } from "@/models/catalog";
import { selectedMenu } from "./selectedMenu";

/** What the customer can pick right now, as managed in the admin catalog. */
export type BookingCatalog = {
  dishes: readonly (Dish & { active?: boolean })[];
  menuSets: readonly MenuSet[];
};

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
