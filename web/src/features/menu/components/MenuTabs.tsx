"use client";

import { Suspense } from "react";

import { ApiErrorState } from "@/components/ui/ApiErrorState";
import { SearchField } from "@/components/ui/SearchField";
import { Skeleton } from "@/components/ui/Skeleton";
import { Tabs } from "@/components/ui/Tabs";
import { MENU_TAB } from "@/constants/siteAnchors";
import { useSearchQuery } from "@/hooks/useSearchQuery";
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

  return (
    <Tabs
      items={[
        { value: MENU_TAB.Dishes, label: `Món ăn${count(dishes.length)}` },
        { value: MENU_TAB.Sets, label: `Set thực đơn${count(sets.length)}` },
      ]}
      headerClassName="menu-tabs-head"
      header={
        <SearchField
          id="menu-search"
          label="Tìm trong thực đơn"
          placeholder="Tìm món hoặc set, ví dụ: gà nướng, lẩu, họp mặt"
          value={query}
          summary={`Tìm thấy ${dishes.length} món và ${sets.length} set`}
          onChange={(next) => onQueryChange?.(next)}
        />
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
