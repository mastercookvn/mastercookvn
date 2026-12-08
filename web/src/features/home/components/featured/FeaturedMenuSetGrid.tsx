"use client";

import { ApiErrorState } from "@/components/ui/ApiErrorState";
import { Skeleton } from "@/components/ui/Skeleton";

import { MenuSetGrid } from "@/features/menu/components/sets/MenuSetGrid";
import {
  CATALOG_STATUS,
  useStorefrontCatalog,
} from "@/features/menu/lib/storefrontCatalog";

export function FeaturedMenuSetGrid() {
  const state = useStorefrontCatalog();

  if (state.status === CATALOG_STATUS.Failed) {
    return <ApiErrorState error={state.error} onRetry={state.retry} />;
  }
  if (state.status === CATALOG_STATUS.Loading) {
    return <Skeleton className="h-96 w-full" />;
  }
  return (
    <MenuSetGrid
      sets={state.catalog.menuSets}
      categories={state.catalog.categories}
    />
  );
}
