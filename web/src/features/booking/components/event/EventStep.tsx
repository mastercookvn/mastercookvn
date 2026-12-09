"use client";

import { PlusIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { useToast } from "@/components/ui/Toast";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";
import { NEW_BOOKING_MEAL, type BookingMeal } from "@/lib/demoStore";

import { MealPager } from "@/features/booking/components/flow/MealPager";
import { copyMeal } from "@/features/booking/lib/copyMeal";
import { mealInfoFieldErrors } from "@/features/booking/lib/estimate";
import { useMealPager } from "@/features/booking/lib/mealPager";
import { useBookingMeals } from "@/features/booking/lib/useBookingMeals";

import { MealInfoCard } from "./MealInfoCard";

export function EventStep({ showErrors }: { showErrors: boolean }) {
  const { meals, setMeals, updateMeal } = useBookingMeals();
  const { goTo } = useMealPager(meals.length);
  const today = useToday();
  const settings = useBusinessSettings();
  const showToast = useToast();
  const last = meals.at(-1);
  const blankMeal = (): BookingMeal => ({
    ...NEW_BOOKING_MEAL,
    dishIds: [],
    services: [],
  });
  const addMeal = (meal: BookingMeal, copied: boolean) => {
    const added = meals.length;
    setMeals([...meals, meal]);
    goTo(added);
    showToast(
      copied
        ? `Bữa ${added + 1} đã điền giống bữa ${added}, chỉ cần chọn ngày`
        : `Đã thêm bữa ${added + 1}, bắt đầu từ thông tin trống`,
      "info"
    );
    requestAnimationFrame(() =>
      document
        .getElementById(`meal-date-${added}`)
        ?.focus({ preventScroll: true })
    );
  };
  const errorsOf = (index: number) =>
    showErrors ? mealInfoFieldErrors(meals[index], today, settings) : {};

  return (
    <>
      <MealPager
        count={meals.length}
        invalid={meals.map(
          (_, index) => Object.keys(errorsOf(index)).length > 0
        )}
      >
        {(index) => (
          <MealInfoCard
            meal={meals[index]}
            index={index}
            errors={errorsOf(index)}
            removable={meals.length > 1}
            onChange={(patch) => updateMeal(index, patch)}
            onRemove={() => setMeals(meals.filter((_, i) => i !== index))}
          />
        )}
      </MealPager>
      {last ? (
        <div className="meal-add">
          <div className="meal-add-text">
            <p className="meal-add-title">Thêm bữa {meals.length + 1}</p>
            <p id="meal-add-hint" className="meal-add-hint">
              Mỗi bữa có thực đơn riêng. Điền sẵn giống bữa {meals.length} cho
              nhanh, hoặc bắt đầu bữa trống.
            </p>
          </div>
          <div
            className="meal-add-actions"
            role="group"
            aria-describedby="meal-add-hint"
          >
            <Button size="sm" onClick={() => addMeal(blankMeal(), false)}>
              <PlusIcon size={16} />
              Bữa trống
            </Button>
            <Button
              size="sm"
              variant="primary"
              onClick={() => addMeal(copyMeal(last, { date: "" }), true)}
            >
              <PlusIcon size={16} />
              Giống bữa {meals.length}
            </Button>
          </div>
        </div>
      ) : null}
    </>
  );
}
