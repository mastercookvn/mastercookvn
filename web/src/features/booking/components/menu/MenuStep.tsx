"use client";

import { useDemoState } from "@/lib/demoStore";

import { BookingMealCard } from "@/features/booking/components/flow/BookingMealCard";
import { MealPager } from "@/features/booking/components/flow/MealPager";
import { mealMenuErrors } from "@/features/booking/lib/estimate";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealMenuFields } from "./MealMenuFields";

export function MenuStep({ showErrors }: { showErrors: boolean }) {
  const { meals, updateMeal } = useBookingMeals();
  const dishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const services = useDemoState((state) => state.services);
  const catalog = { dishes, menuSets, services };
  const errorsOf = (index: number) =>
    showErrors ? mealMenuErrors(meals[index], catalog) : [];

  return (
    <MealPager
      count={meals.length}
      invalid={meals.map((_, index) => errorsOf(index).length > 0)}
    >
      {(index) => (
        <BookingMealCard
          meal={meals[index]}
          index={index}
          errors={errorsOf(index)}
        >
          <div className="meal-field-group">
            <MealMenuFields
              meal={meals[index]}
              idPrefix={`menu-${index}`}
              onChange={(patch) => updateMeal(index, patch)}
            />
          </div>
        </BookingMealCard>
      )}
    </MealPager>
  );
}
