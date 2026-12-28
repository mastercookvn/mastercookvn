import type { Dish } from "@/models/catalog";

export function selectedMenu(
  ids: readonly string[],
  dishes: readonly (Dish & { active?: boolean })[],
  names: Record<string, string> = {}
) {
  return [...new Set(ids)].map((id) => {
    const dish = dishes.find((item) => item.id === id);
    const unavailable = !dish || dish.active === false;
    const label = dish
      ? dish.name + (unavailable ? " (đã ngưng phục vụ)" : "")
      : names[id]
        ? `${names[id]} (không còn trong danh mục)`
        : `Món không còn trong danh mục (mã ${id})`;
    return { id, label, unavailable };
  });
}
