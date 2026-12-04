"use client";

import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { useQueryParam } from "@/hooks/useQueryParam";
import { DISH_CATEGORY_LABEL, type DishCategory } from "@/constants/catalog";
import type { CatalogDish } from "@/models/catalog";

import { SearchEmptyState } from "../SearchEmptyState";

import { DishCard } from "./DishCard";
import { DishCategoryFilter } from "./DishCategoryFilter";

function parseCategory(value: string | null): DishCategory | null {
  return value && value in DISH_CATEGORY_LABEL ? (value as DishCategory) : null;
}

export function DishGrid({
  dishes: matchingDishes,
  query,
  onClearQuery,
}: {
  /** Active dishes that match the search. */
  dishes: readonly CatalogDish[];
  query: string;
  onClearQuery: () => void;
}) {
  const [value, setValue] = useQueryParam("category");
  const category = parseCategory(value);
  const dishes = matchingDishes.filter(
    (dish) => !category || dish.category === category
  );
  const searching = Boolean(query.trim());
  const counts = Object.fromEntries(
    Object.keys(DISH_CATEGORY_LABEL).map((key) => [
      key,
      matchingDishes.filter((dish) => dish.category === key).length,
    ])
  ) as Record<DishCategory, number>;

  return (
    <>
      <DishCategoryFilter
        active={category}
        counts={counts}
        onChange={setValue}
      />
      {dishes.length ? (
        <div className="dish-grid">
          {dishes.map((dish, index) => (
            <DishCard
              key={dish.id}
              dish={dish}
              query={query}
              index={index % 4}
            />
          ))}
        </div>
      ) : searching && category && matchingDishes.length ? (
        <EmptyState className="search-empty">
          <p>
            Mục {DISH_CATEGORY_LABEL[category]} không có món nào khớp, nhưng có{" "}
            {matchingDishes.length} món ở mục khác.
          </p>
          <Button size="sm" onClick={() => setValue(null)}>
            Xem ở tất cả các mục
          </Button>
        </EmptyState>
      ) : searching ? (
        <SearchEmptyState query={query} what="món" onClear={onClearQuery} />
      ) : (
        <EmptyState>Chưa có món nào.</EmptyState>
      )}
    </>
  );
}
