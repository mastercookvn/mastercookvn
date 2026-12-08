"use client";

import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { useQueryParam } from "@/hooks/useQueryParam";

import type {
  StorefrontCategory,
  StorefrontDish,
} from "@/features/menu/lib/storefrontCatalog";

import { SearchEmptyState } from "../SearchEmptyState";

import { DishCard } from "./DishCard";
import { DishCategoryFilter } from "./DishCategoryFilter";

export function DishGrid({
  categories,
  dishes: matchingDishes,
  query,
  onClearQuery,
}: {
  categories: readonly StorefrontCategory[];
  /** Serving dishes that match the search. */
  dishes: readonly StorefrontDish[];
  query: string;
  onClearQuery: () => void;
}) {
  const [value, setValue] = useQueryParam("category");
  const category =
    categories.find((candidate) => candidate.id === value) ?? null;
  const dishes = matchingDishes.filter(
    (dish) => !category || dish.categoryId === category.id
  );
  const searching = Boolean(query.trim());
  const counts = new Map<string, number>();
  for (const dish of matchingDishes) {
    counts.set(dish.categoryId, (counts.get(dish.categoryId) ?? 0) + 1);
  }

  return (
    <>
      <DishCategoryFilter
        categories={categories}
        activeId={category?.id ?? null}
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
            Mục {category.name} không có món nào khớp, nhưng có{" "}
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
