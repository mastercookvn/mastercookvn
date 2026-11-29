"use client";

import { BookingMealCard } from "@/features/booking/components/flow/BookingMealCard";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealServiceFields } from "./MealServiceFields";

export function ServicesStep() {
  const { meals, updateMeal } = useBookingMeals();

  return meals.map((meal, index) => (
    <BookingMealCard key={index} meal={meal} index={index}>
      <div className="meal-field-group">
        <MealServiceFields
          meal={meal}
          idPrefix={`meal-${index}`}
          onChange={(patch) => updateMeal(index, patch)}
        />
      </div>
    </BookingMealCard>
  ));
}
