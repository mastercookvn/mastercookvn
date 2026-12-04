"use client";

import { Select } from "@/components/ui/Select";
import { DISH_CATEGORY_LABEL, type DishCategory } from "@/constants/catalog";

const CATEGORIES = Object.keys(DISH_CATEGORY_LABEL) as DishCategory[];
const ALL_CATEGORIES = "all";

export function DishCategoryFilter({
  active,
  counts,
  onChange,
}: {
  active: DishCategory | null;
  /** Dishes per category among those matching the search. */
  counts: Record<DishCategory, number>;
  onChange: (category: DishCategory | null) => void;
}) {
  const total = CATEGORIES.reduce((sum, category) => sum + counts[category], 0);
  return (
    <div className="dish-category-filter">
      <label htmlFor="dish-category">Loại món</label>
      <Select
        id="dish-category"
        className="dish-category-select"
        options={[
          { value: ALL_CATEGORIES, label: `Tất cả · ${total}` },
          ...CATEGORIES.map((category) => ({
            value: category,
            label: `${DISH_CATEGORY_LABEL[category]} · ${counts[category]}`,
          })),
        ]}
        value={active ?? ALL_CATEGORIES}
        onValueChange={(value) =>
          onChange(value === ALL_CATEGORIES ? null : (value as DishCategory))
        }
      />
    </div>
  );
}
