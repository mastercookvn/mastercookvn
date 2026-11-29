"use client";

import {
  updateDemoState,
  useDemoState,
  type BookingMeal,
} from "@/lib/demoStore";

export function useBookingMeals() {
  const meals = useDemoState((state) => state.estimate);
  const setMeals = (estimate: BookingMeal[]) => updateDemoState({ estimate });
  const updateMeal = (index: number, patch: Partial<BookingMeal>) =>
    setMeals(
      meals.map((meal, i) => (i === index ? { ...meal, ...patch } : meal))
    );

  return { meals, setMeals, updateMeal };
}
