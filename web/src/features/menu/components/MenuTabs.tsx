"use client";

import { Suspense } from "react";

import { ApiErrorState } from "@/components/ui/ApiErrorState";
import { SearchField } from "@/components/ui/SearchField";
import { Skeleton } from "@/components/ui/Skeleton";
import { Tabs } from "@/components/ui/Tabs";
import { MENU_TAB } from "@/constants/siteAnchors";
import { useSearchQuery } from "@/hooks/useSearchQuery";
import { useQueryParam } from "@/hooks/useQueryParam";
import { matchesSearch } from "@/lib/search";

import { DishGrid } from "@/features/menu/components/dishes/DishGrid";
import { MenuSetGrid } from "@/features/menu/components/sets/MenuSetGrid";
import {
  CATALOG_STATUS,
  categoryNameOf,
  useStorefrontCatalog,
  type StorefrontCatalog,
} from "@/features/menu/lib/storefrontCatalog";

import { CustomMenuHint } from "./CustomMenuHint";
import { DishCategoryFilter } from "./dishes/DishCategoryFilter";

const LOADING_CARD_COUNT = 4;

function MenuCatalog({
  catalog,
  query,
  onQueryChange,
}: {
  catalog: StorefrontCatalog;
  query: string;
  /** Absent while the address bar is not read yet. */
  onQueryChange?: (query: string) => void;
}) {
  const { categories } = catalog;
  const [categoryValue, setCategoryValue] = useQueryParam("category");
  const [activeTab] = useQueryParam("tab");
  const activeCategory =
    categories.find((category) => category.id === categoryValue) ?? null;
  const dishes = catalog.dishes.filter((dish) =>
    matchesSearch(query, [
      dish.name,
      dish.description,
      categoryNameOf(categories, dish.categoryId),
    ])
  );
  const sets = catalog.menuSets.filter((set) =>
    matchesSearch(query, [
      set.name,
      set.description,
      ...set.dishes.map((dish) => dish.name),
    ])
  );
  const searching = Boolean(query.trim());
  const count = (total: number) => (searching ? ` · ${total}` : "");
  const categoryCounts = new Map<string, number>();
  for (const dish of dishes) {
    categoryCounts.set(
      dish.categoryId,
      (categoryCounts.get(dish.categoryId) ?? 0) + 1
    );
  }

  return (
    <Tabs
      items={[
        { value: MENU_TAB.Dishes, label: `Món ăn${count(dishes.length)}` },
        { value: MENU_TAB.Sets, label: `Set thực đơn${count(sets.length)}` },
      ]}
      headerClassName="menu-tabs-head"
      header={
        <div className="menu-search-tools">
          <SearchField
            id="menu-search"
            label="Tìm trong thực đơn"
            placeholder="Tìm món hoặc set, ví dụ: gà nướng, lẩu, họp mặt"
            value={query}
            summary={`Tìm thấy ${dishes.length} món và ${sets.length} set`}
            onChange={(next) => onQueryChange?.(next)}
          />
          {!activeTab || activeTab === MENU_TAB.Dishes ? (
            <DishCategoryFilter
              categories={categories}
              activeId={activeCategory?.id ?? null}
              counts={categoryCounts}
              onChange={setCategoryValue}
            />
          ) : null}
        </div>
      }
      panelClassName="tab-panel page-stack"
      panels={{
        [MENU_TAB.Dishes]: (
          <>
            <Suspense fallback={null}>
              <DishGrid
                categories={categories}
                dishes={dishes}
                query={query}
                categoryId={activeCategory?.id ?? null}
                onCategoryChange={setCategoryValue}
                onClearQuery={() => onQueryChange?.("")}
              />
            </Suspense>
            <CustomMenuHint />
          </>
        ),
        [MENU_TAB.Sets]: (
          <MenuSetGrid
            sets={sets}
            categories={categories}
            query={query}
            onClearQuery={() => onQueryChange?.("")}
          />
        ),
      }}
    />
  );
}

function SearchableMenu({ catalog }: { catalog: StorefrontCatalog }) {
  const [query, setQuery] = useSearchQuery();
  return (
    <MenuCatalog catalog={catalog} query={query} onQueryChange={setQuery} />
  );
}

export function MenuTabs() {
  const state = useStorefrontCatalog();

  if (state.status === CATALOG_STATUS.Failed) {
    return <ApiErrorState error={state.error} onRetry={state.retry} />;
  }
  if (state.status === CATALOG_STATUS.Loading) {
    return (
      <div className="page-stack" role="status" aria-label="Đang tải thực đơn">
        <Skeleton className="h-12 w-2/5" />
        <div className="dish-grid">
          {Array.from({ length: LOADING_CARD_COUNT }, (_, index) => (
            <Skeleton key={index} className="h-72 w-full" />
          ))}
        </div>
      </div>
    );
  }

  return (
    <Suspense fallback={<MenuCatalog catalog={state.catalog} query="" />}>
      <SearchableMenu catalog={state.catalog} />
    </Suspense>
  );
}
