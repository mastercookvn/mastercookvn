"use client";

import { DishPicker } from "@/components/ui/DishPicker";
import { SegmentedControl } from "@/components/ui/SegmentedControl";
import { MENU_MODE, MENU_MODE_LABEL } from "@/constants/booking";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useDemoState, type BookingMeal } from "@/lib/demoStore";

import { MenuSetDishList } from "@/features/menu/components/sets/MenuSetDishList";

import { MenuSetSelect } from "./MenuSetSelect";
import { selectedMenu } from "../../lib/selectedMenu";

const MODE_OPTIONS = Object.values(MENU_MODE).map((value) => ({
  value,
  label: MENU_MODE_LABEL[value],
}));

export function MealMenuFields({
  meal,
  idPrefix,
  onChange,
}: {
  meal: BookingMeal;
  idPrefix: string;
  onChange: (patch: Partial<BookingMeal>) => void;
}) {
  const { recommendedDishCount } = useBusinessSettings();
  const allDishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const categories = useDemoState((state) => state.categories);
  const setDishIds =
    menuSets.find((set) => set.id === meal.setId)?.dishIds ?? [];

  return (
    <>
      <SegmentedControl
        label="Cách chọn thực đơn"
        options={MODE_OPTIONS}
        value={meal.mode}
        onChange={(mode) => onChange({ mode })}
      />
      {meal.mode === MENU_MODE.Set ? (
        <>
          <MenuSetSelect
            id={`${idPrefix}-set`}
            value={meal.setId}
            onChange={(setId) => onChange({ setId })}
          />
          <MenuSetDishList
            courses={categories.map((category) => ({
              id: category.id,
              name: category.name,
              dishes: allDishes.filter(
                (dish) =>
                  dish.category === category.id && setDishIds.includes(dish.id)
              ),
            }))}
          />
        </>
      ) : (
        <>
          <DishPicker
            dishes={allDishes.filter((dish) => dish.active)}
            selectedIds={meal.dishIds}
            onChange={(dishIds) =>
              onChange({
                dishIds,
                dishNames: Object.fromEntries(
                  dishIds.flatMap((id) => {
                    const name =
                      allDishes.find((dish) => dish.id === id)?.name ??
                      meal.dishNames?.[id];
                    return name ? [[id, name]] : [];
                  })
                ),
              })
            }
            label="Tìm món để thêm vào thực đơn"
            emptyText={`Chưa chọn món nào, gõ tên món để tìm. Nên chọn từ ${recommendedDishCount} món.`}
          />
          {selectedMenu(meal.dishIds, allDishes, meal.dishNames)
            .filter((item) => item.unavailable)
            .map(({ id, label }) => (
              <p key={id} className="l-between">
                {label}{" "}
                <button
                  type="button"
                  className="text-link"
                  onClick={() =>
                    onChange({
                      dishIds: meal.dishIds.filter((value) => value !== id),
                    })
                  }
                >
                  Bỏ món
                </button>
              </p>
            ))}
        </>
      )}
    </>
  );
}
