"use client";

import { PlusIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { useToday } from "@/hooks/useToday";
import { NEW_BOOKING_MEAL } from "@/lib/demoStore";

import { mealInfoErrors } from "@/features/booking/lib/estimate";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealInfoCard } from "./MealInfoCard";

export function EventStep({ showErrors }: { showErrors: boolean }) {
  const { meals, setMeals, updateMeal } = useBookingMeals();
  const today = useToday();

  return (
    <>
      {meals.map((meal, index) => (
        <MealInfoCard
          key={index}
          meal={meal}
          index={index}
          errors={showErrors ? mealInfoErrors(meal, today) : []}
          removable={meals.length > 1}
          onChange={(patch) => updateMeal(index, patch)}
          onRemove={() => setMeals(meals.filter((_, i) => i !== index))}
        />
      ))}
      <div>
        <Button
          onClick={() =>
            setMeals([
              ...meals,
              { ...NEW_BOOKING_MEAL, eventType: meals[0]?.eventType ?? "" },
            ])
          }
        >
          <PlusIcon size={18} />
          Thêm bữa
        </Button>
      </div>
    </>
  );
}
