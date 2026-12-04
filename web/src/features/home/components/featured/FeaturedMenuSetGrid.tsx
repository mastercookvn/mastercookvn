"use client";

import { useDemoState } from "@/lib/demoStore";

import { MenuSetGrid } from "@/features/menu/components/sets/MenuSetGrid";

export function FeaturedMenuSetGrid() {
  const menuSets = useDemoState((state) => state.menuSets);
  const dishes = useDemoState((state) => state.dishes);
  return (
    <MenuSetGrid
      sets={menuSets.filter((set) => set.active !== false)}
      dishes={dishes}
    />
  );
}
