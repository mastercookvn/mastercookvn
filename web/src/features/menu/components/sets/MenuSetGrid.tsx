"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { useSpotlightTarget } from "@/hooks/useSpotlightTarget";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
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
  const target = useSpotlightTarget();
  const { pageItems, pagination } = usePagination(
    sets,
    PAGE_SIZE.MenuSetCards,
    {
      resetKey: query,
      focusIndex: sets.findIndex(
        (set) => SITE_ANCHOR.menuSet(set.id) === target
      ),
    }
  );

  if (!sets.length) {
    return query.trim() && onClearQuery ? (
      <SearchEmptyState query={query} what="set" onClear={onClearQuery} />
    ) : (
      <EmptyState>Chưa có set thực đơn nào.</EmptyState>
    );
  }

  return (
    <div>
      <div className="l-grid l-grid-3">
        {pageItems.map((set, index) => (
          <MenuSetCard
            key={set.id}
            set={set}
            categories={categories}
            query={query}
            index={index}
          />
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang set thực đơn" />
    </div>
  );
}
