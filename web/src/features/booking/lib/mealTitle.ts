import type { BookingMeal } from "@/lib/demoStore";

export const mealTitle = (meal: BookingMeal, fallback: string) =>
  meal.name.trim() || fallback;

/** "14/12/2026 · 11:00–14:00". */
export const mealWhen = (meal: BookingMeal) =>
  meal.date ? `${meal.date} · ${meal.startTime}–${meal.endTime}` : "";
