"use client";

import { BowlIcon } from "@/components/icons";
import { useCategoryName } from "@/lib/catalog";
import type { CatalogDish } from "@/models/catalog";

import { SearchPicker } from "./SearchPicker";

export function DishPicker({
  dishes,
  selectedIds,
  onChange,
  label = "Tìm món để thêm vào set",
  emptyText = "Chưa chọn món nào.",
}: {
  dishes: CatalogDish[];
  selectedIds: string[];
  onChange: (ids: string[]) => void;
  label?: string;
  emptyText?: string;
}) {
  const categoryName = useCategoryName();
  return (
    <SearchPicker
      options={dishes.map((dish) => ({
        id: dish.id,
        name: dish.name,
        meta: categoryName(dish.category),
        price: dish.price,
        imageKey: dish.imageKey,
      }))}
      selectedIds={selectedIds}
      onChange={onChange}
      label={label}
      placeholder="Tìm món theo tên hoặc loại, ví dụ: lẩu"
      emptyText={emptyText}
      fallbackIcon={<BowlIcon size={18} />}
    />
  );
}
