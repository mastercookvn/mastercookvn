"use client";

import { Select } from "@/components/ui/Select";

import type { StorefrontCategory } from "@/features/menu/lib/storefrontCatalog";

const ALL_CATEGORIES = "all";

export function DishCategoryFilter({
  categories,
  activeId,
  onChange,
}: {
  categories: readonly StorefrontCategory[];
  activeId: string | null;
  onChange: (categoryId: string | null) => void;
}) {
  return (
    <div className="dish-category-filter">
      <label htmlFor="dish-category">Loại món</label>
      <Select
        id="dish-category"
        className="dish-category-select"
        options={[
          { value: ALL_CATEGORIES, label: "Tất cả" },
          ...categories.map((category) => ({
            value: category.id,
            label: category.name,
          })),
        ]}
        value={activeId ?? ALL_CATEGORIES}
        onValueChange={(value) =>
          onChange(value === ALL_CATEGORIES ? null : value)
        }
      />
    </div>
  );
}
