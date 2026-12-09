"use client";

import { BookingMealCard } from "@/features/booking/components/flow/BookingMealCard";
import { MealPager } from "@/features/booking/components/flow/MealPager";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealServiceFields } from "./MealServiceFields";

export function ServicesStep() {
  const { meals, updateMeal } = useBookingMeals();

  return (
    <MealPager count={meals.length}>
      {(index) => (
        <BookingMealCard meal={meals[index]} index={index}>
          <div className="meal-field-group">
            <MealServiceFields
              meal={meals[index]}
              idPrefix={`meal-${index}`}
              onChange={(patch) => updateMeal(index, patch)}
            />
          </div>
        </BookingMealCard>
      )}
    </MealPager>
  );
}
