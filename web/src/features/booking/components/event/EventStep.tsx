"use client";

import { useState } from "react";

import { PlusIcon } from "@/components/icons";
import { useToast } from "@/components/ui/Toast";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";

import { copyMeal } from "@/features/booking/lib/copyMeal";
import { mealInfoFieldErrors } from "@/features/booking/lib/estimate";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealInfoCard } from "./MealInfoCard";

export function EventStep({ showErrors }: { showErrors: boolean }) {
  const { meals, setMeals, updateMeal } = useBookingMeals();
  const today = useToday();
  const settings = useBusinessSettings();
  const showToast = useToast();
  const [addedIndex, setAddedIndex] = useState<number | null>(null);
  const last = meals.at(-1);

  return (
    <>
      {meals.map((meal, index) => (
        <MealInfoCard
          key={index}
          meal={meal}
          index={index}
          errors={showErrors ? mealInfoFieldErrors(meal, today, settings) : {}}
          removable={meals.length > 1}
          added={index === addedIndex}
          onChange={(patch) => updateMeal(index, patch)}
          onRemove={() => {
            setAddedIndex(null);
            setMeals(meals.filter((_, i) => i !== index));
          }}
        />
      ))}
      {last ? (
        <div className="meal-add">
          <div className="meal-add-row">
            <button
              type="button"
              className="meal-add-button"
              aria-describedby="meal-add-hint"
              onClick={() => {
                const added = meals.length;
                setMeals([...meals, copyMeal(last, { date: "" })]);
                setAddedIndex(added);
                showToast(
                  `Bữa ${added + 1} đã điền giống bữa ${added}, chỉ cần chọn ngày`,
                  "info"
                );
                requestAnimationFrame(() => {
                  document
                    .getElementById(`booking-meal-${added}`)
                    ?.scrollIntoView({ behavior: "smooth", block: "start" });
                  document.getElementById(`meal-date-${added}`)?.focus({
                    preventScroll: true,
                  });
                });
              }}
            >
              <PlusIcon size={20} />
              Thêm bữa {meals.length + 1}
            </button>
          </div>
          <p id="meal-add-hint" className="meal-add-hint">
            Điền sẵn giống bữa {meals.length}, bạn chỉ cần chọn ngày.
          </p>
        </div>
      ) : null}
    </>
  );
}
