import type { BookingMeal } from "@/lib/demoStore";

/**
 * Fills a meal exactly like `source`: place, time, tables, menu and services.
 * The date stays the target's own, since two meals rarely share one.
 */
export const copyMeal = (
  source: BookingMeal,
  target: Pick<BookingMeal, "date">
): BookingMeal => ({
  ...source,
  date: target.date,
  dishIds: [...source.dishIds],
  services: source.services.map((service) => ({ ...service })),
});
