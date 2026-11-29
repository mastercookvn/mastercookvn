"use client";

import { useDemoState } from "@/lib/demoStore";

import { BookingMealCard } from "@/features/booking/components/flow/BookingMealCard";
import { mealMenuErrors } from "@/features/booking/lib/estimate";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealMenuFields } from "./MealMenuFields";

export function MenuStep({ showErrors }: { showErrors: boolean }) {
  const { meals, updateMeal } = useBookingMeals();
  const dishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const services = useDemoState((state) => state.services);
  const catalog = { dishes, menuSets, services };

  return meals.map((meal, index) => (
    <BookingMealCard
      key={index}
      meal={meal}
      index={index}
      errors={showErrors ? mealMenuErrors(meal, catalog) : []}
    >
      <div className="meal-field-group">
        <MealMenuFields
          meal={meal}
          idPrefix={`menu-${index}`}
          onChange={(patch) => updateMeal(index, patch)}
        />
      </div>
    </BookingMealCard>
  ));
}
