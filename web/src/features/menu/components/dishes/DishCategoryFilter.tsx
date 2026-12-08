"use client";

import { Select } from "@/components/ui/Select";

import type { StorefrontCategory } from "@/features/menu/lib/storefrontCatalog";

const ALL_CATEGORIES = "all";

export function DishCategoryFilter({
  categories,
  activeId,
  counts,
  onChange,
}: {
  categories: readonly StorefrontCategory[];
  activeId: string | null;
  /** Dishes per category id among those matching the search. */
  counts: ReadonlyMap<string, number>;
  onChange: (categoryId: string | null) => void;
}) {
  const total = categories.reduce(
    (sum, category) => sum + (counts.get(category.id) ?? 0),
    0
  );
  return (
    <div className="dish-category-filter">
      <label htmlFor="dish-category">Loại món</label>
      <Select
        id="dish-category"
        className="dish-category-select"
        options={[
          { value: ALL_CATEGORIES, label: `Tất cả · ${total}` },
          ...categories.map((category) => ({
            value: category.id,
            label: `${category.name} · ${counts.get(category.id) ?? 0}`,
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
