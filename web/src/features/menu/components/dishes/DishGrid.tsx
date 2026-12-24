"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { useSpotlightTarget } from "@/hooks/useSpotlightTarget";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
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
  const target = useSpotlightTarget();
  const { pageItems, pagination } = usePagination(dishes, PAGE_SIZE.DishCards, {
    resetKey: `${categoryId ?? ""}:${query}`,
    focusIndex: dishes.findIndex(
      (dish) => SITE_ANCHOR.dish(dish.id) === target
    ),
  });
  return (
    <>
      {dishes.length ? (
        <>
          <div className="dish-grid">
            {pageItems.map((dish, index) => (
              <DishCard
                key={dish.id}
                dish={dish}
                query={query}
                index={index % 4}
              />
            ))}
          </div>
          <Pagination {...pagination} label="Phân trang món" />
        </>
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
