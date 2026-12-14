import { useEffect, useState } from "react";

import {
  listDishCategories,
  listDishes,
  listMenuSets,
  listServices,
} from "@/lib/api/catalog";
import type { components } from "@/lib/api/schema";

type DishView = components["schemas"]["DishView"];

type Page<Item> = { items?: Item[]; hasNext?: boolean };

/** UC-DT-01: the catalog a customer browses. Prices are per standard 10-person table. */
export type StorefrontCategory = {
  id: string;
  name: string;
};

export type StorefrontDish = {
  id: string;
  categoryId: string;
  name: string;
  description: string;
  price: number;
  imageUrl?: string;
};

export type StorefrontMenuSet = {
  id: string;
  name: string;
  description: string;
  /** BR04: the sum of its dishes' standard prices, computed by Spring. */
  price: number;
  dishes: StorefrontDish[];
};

/** Add-on services, priced per their own unit (bàn, gói, buổi…). */
export type StorefrontService = {
  id: string;
  name: string;
  description: string;
  unit: string;
  price: number;
};

export type StorefrontCatalog = {
  /** In the manager's sort order. */
  categories: StorefrontCategory[];
  dishes: StorefrontDish[];
  menuSets: StorefrontMenuSet[];
  services: StorefrontService[];
};

/** Largest page Spring serves (PageQuery size ≤ 100). */
const PAGE_SIZE = 100;

async function fetchAllPages<Item>(
  fetchPage: (page: number) => Promise<Page<Item>>
): Promise<Item[]> {
  const items: Item[] = [];
  for (let page = 0; ; page++) {
    const result = await fetchPage(page);
    items.push(...(result.items ?? []));
    if (!result.hasNext) return items;
  }
}

const toStorefrontDish = (dish: DishView): StorefrontDish => ({
  id: dish.id ?? "",
  categoryId: dish.categoryId ?? "",
  name: dish.name ?? "",
  description: dish.description ?? "",
  price: dish.standardPrice ?? 0,
  imageUrl: dish.imageUrl,
});

async function fetchStorefrontCatalog(): Promise<StorefrontCatalog> {
  // Ask for serving records explicitly: a signed-in manager would otherwise also get stopped ones.
  const [categoryViews, dishViews, menuSetViews, serviceViews] =
    await Promise.all([
      fetchAllPages((page) =>
        listDishCategories({ active: true, page, size: PAGE_SIZE })
      ),
      fetchAllPages((page) =>
        listDishes({ available: true, page, size: PAGE_SIZE })
      ),
      fetchAllPages((page) =>
        listMenuSets({ available: true, page, size: PAGE_SIZE })
      ),
      fetchAllPages((page) =>
        listServices({ active: true, page, size: PAGE_SIZE })
      ),
    ]);

  const categories = categoryViews.map((category) => ({
    id: category.id ?? "",
    name: category.name ?? "",
  }));
  const activeCategoryIds = new Set(categories.map((category) => category.id));

  return {
    categories,
    // Managers also get available dishes of stopped categories, which are not served (BR04).
    dishes: dishViews
      .map(toStorefrontDish)
      .filter((dish) => activeCategoryIds.has(dish.categoryId)),
    menuSets: menuSetViews.map((set) => ({
      id: set.id ?? "",
      name: set.name ?? "",
      description: set.description ?? "",
      price: set.standardPrice ?? 0,
      dishes: (set.dishes ?? []).map(toStorefrontDish),
    })),
    services: serviceViews.map((service) => ({
      id: service.id ?? "",
      name: service.name ?? "",
      description: service.description ?? "",
      unit: service.unit ?? "",
      price: service.unitPrice ?? 0,
    })),
  };
}

/** Home sections, the menu and services pages and the header search mount together: share one request. */
let pendingCatalog: Promise<StorefrontCatalog> | null = null;

function loadStorefrontCatalog(): Promise<StorefrontCatalog> {
  pendingCatalog ??= fetchStorefrontCatalog().finally(() => {
    pendingCatalog = null;
  });
  return pendingCatalog;
}

export const CATALOG_STATUS = {
  Loading: "loading",
  Ready: "ready",
  Failed: "failed",
} as const;

export type StorefrontCatalogState =
  | { status: typeof CATALOG_STATUS.Loading }
  | { status: typeof CATALOG_STATUS.Ready; catalog: StorefrontCatalog }
  | { status: typeof CATALOG_STATUS.Failed; error: unknown };

/** Loads in the browser only: the API base URL is served at request time. */
export function useStorefrontCatalog({
  enabled = true,
}: { enabled?: boolean } = {}): StorefrontCatalogState & {
  retry: () => void;
} {
  const [state, setState] = useState<StorefrontCatalogState>({
    status: CATALOG_STATUS.Loading,
  });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!enabled) return;
    let current = true;
    loadStorefrontCatalog().then(
      (catalog) => {
        if (current) setState({ status: CATALOG_STATUS.Ready, catalog });
      },
      (error: unknown) => {
        console.error("Could not load the storefront catalog", error);
        if (current) setState({ status: CATALOG_STATUS.Failed, error });
      }
    );
    return () => {
      current = false;
    };
  }, [attempt, enabled]);

  return {
    ...state,
    retry: () => {
      setState({ status: CATALOG_STATUS.Loading });
      setAttempt((previous) => previous + 1);
    },
  };
}

export const categoryNameOf = (
  categories: readonly StorefrontCategory[],
  categoryId: string
) => categories.find((category) => category.id === categoryId)?.name ?? "";

/** Dishes grouped by category in the manager's order, for a set's course list. */
export const coursesOf = (
  dishes: readonly StorefrontDish[],
  categories: readonly StorefrontCategory[]
) =>
  categories.map((category) => ({
    id: category.id,
    name: category.name,
    dishes: dishes.filter((dish) => dish.categoryId === category.id),
  }));

/** The set's photo is the first of its dishes that has one. */
export const menuSetImageUrl = (set: StorefrontMenuSet) =>
  set.dishes.find((dish) => dish.imageUrl)?.imageUrl;
