"use client";

import { DishCard } from "@/features/menu/components/dishes/DishCard";
import {
  CATALOG_STATUS,
  useStorefrontCatalog,
} from "@/features/menu/lib/storefrontCatalog";

import { SectionHeading } from "@/features/home/components/SectionHeading";

const FEATURED_DISH_COUNT = 4;

/** Hidden until the catalog loads; a load failure is logged by useStorefrontCatalog. */
export function FeaturedDishes() {
  const state = useStorefrontCatalog();
  const featured =
    state.status === CATALOG_STATUS.Ready
      ? state.catalog.dishes.slice(0, FEATURED_DISH_COUNT)
      : [];

  if (!featured.length) return null;

  return (
    <section className="band">
      <div className="block-inner">
        <SectionHeading eyebrow="Thực đơn" title="Một số món ăn" />
        <div className="dish-grid">
          {featured.map((dish, index) => (
            <DishCard key={dish.id} dish={dish} index={index} />
          ))}
        </div>
      </div>
    </section>
  );
}
