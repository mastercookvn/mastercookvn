"use client";

import { Suspense } from "react";

import { SearchField } from "@/components/ui/SearchField";
import { Tabs } from "@/components/ui/Tabs";
import { DISH_CATEGORY_LABEL } from "@/constants/catalog";
import { MENU_TAB } from "@/constants/siteAnchors";
import { useSearchQuery } from "@/hooks/useSearchQuery";
import { useDemoState } from "@/lib/demoStore";
import { matchesSearch } from "@/lib/search";
import { menuSetDishes } from "@/models/catalog";

import { DishGrid } from "@/features/menu/components/dishes/DishGrid";
import { MenuSetGrid } from "@/features/menu/components/sets/MenuSetGrid";

import { CustomMenuHint } from "./CustomMenuHint";

function MenuCatalog({
  query,
  onQueryChange,
}: {
  query: string;
  /** Absent while the address bar is not read yet. */
  onQueryChange?: (query: string) => void;
}) {
  const allDishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const activeDishes = allDishes.filter((dish) => dish.active);
  const dishes = activeDishes.filter((dish) =>
    matchesSearch(query, [
      dish.name,
      dish.description,
      DISH_CATEGORY_LABEL[dish.category],
    ])
  );
  const sets = menuSets.filter(
    (set) =>
      set.active !== false &&
      matchesSearch(query, [
        set.name,
        set.suitableFor,
        set.description,
        ...menuSetDishes(set, activeDishes).map((dish) => dish.name),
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
            dishes={allDishes}
            query={query}
            onClearQuery={() => onQueryChange?.("")}
          />
        ),
      }}
    />
  );
}

function SearchableMenu() {
  const [query, setQuery] = useSearchQuery();
  return <MenuCatalog query={query} onQueryChange={setQuery} />;
}

export function MenuTabs() {
  return (
    <Suspense fallback={<MenuCatalog query="" />}>
      <SearchableMenu />
    </Suspense>
  );
}
