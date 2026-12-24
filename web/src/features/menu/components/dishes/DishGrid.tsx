"use client";

import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";

import type {
  StorefrontCategory,
  StorefrontDish,
} from "@/features/menu/lib/storefrontCatalog";

import { SearchEmptyState } from "../SearchEmptyState";

import { DishCard } from "./DishCard";
export function DishGrid({
  categories,
  dishes: matchingDishes,
  query,
  categoryId,
  onCategoryChange,
  onClearQuery,
}: {
  categories: readonly StorefrontCategory[];
  /** Serving dishes that match the search. */
  dishes: readonly StorefrontDish[];
  query: string;
  categoryId: string | null;
  onCategoryChange: (categoryId: string | null) => void;
  onClearQuery: () => void;
}) {
  const category =
    categories.find((candidate) => candidate.id === categoryId) ?? null;
  const dishes = matchingDishes.filter(
    (dish) => !category || dish.categoryId === category.id
  );
  const searching = Boolean(query.trim());
  return (
    <>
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
          <Button size="sm" onClick={() => onCategoryChange(null)}>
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
