import type { Dish } from "@/models/catalog";

export function selectedMenu(
  ids: readonly string[],
  dishes: readonly (Dish & { active?: boolean })[]
) {
  return [...new Set(ids)].map((id) => {
    const dish = dishes.find((item) => item.id === id);
    const unavailable = !dish || dish.active === false;
    const label = dish
      ? dish.name + (unavailable ? " (đã ngưng phục vụ)" : "")
      : "Món không còn trong danh mục";
    return { id, label, unavailable };
  });
}
