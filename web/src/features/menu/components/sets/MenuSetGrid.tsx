"use client";

import { EmptyState } from "@/components/ui/EmptyState";
import type { Dish, MenuSet } from "@/models/catalog";

import { SearchEmptyState } from "../SearchEmptyState";

import { MenuSetCard } from "./MenuSetCard";

export function MenuSetGrid({
  sets,
  dishes,
  query = "",
  onClearQuery,
}: {
  /** Active sets, matching the search when there is one. */
  sets: readonly MenuSet[];
  dishes: readonly Dish[];
  query?: string;
  onClearQuery?: () => void;
}) {
  if (!sets.length) {
    return query.trim() && onClearQuery ? (
      <SearchEmptyState query={query} what="set" onClear={onClearQuery} />
    ) : (
      <EmptyState>Chưa có set thực đơn nào.</EmptyState>
    );
  }

  return (
    <div className="l-grid l-grid-3">
      {sets.map((set, index) => (
        <MenuSetCard
          key={set.id}
          set={set}
          dishes={dishes}
          query={query}
          index={index}
        />
      ))}
    </div>
  );
}
