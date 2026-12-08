"use client";

import { EmptyState } from "@/components/ui/EmptyState";

import type {
  StorefrontCategory,
  StorefrontMenuSet,
} from "@/features/menu/lib/storefrontCatalog";

import { SearchEmptyState } from "../SearchEmptyState";

import { MenuSetCard } from "./MenuSetCard";

export function MenuSetGrid({
  sets,
  categories,
  query = "",
  onClearQuery,
}: {
  /** Serving sets, matching the search when there is one. */
  sets: readonly StorefrontMenuSet[];
  categories: readonly StorefrontCategory[];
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
          categories={categories}
          query={query}
          index={index}
        />
      ))}
    </div>
  );
}
