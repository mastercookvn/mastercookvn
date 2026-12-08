import { BowlIcon } from "@/components/icons";
import { MaskImage } from "@/components/motion/MaskImage";
import { Reveal } from "@/components/motion/Reveal";
import { HighlightText } from "@/components/ui/HighlightText";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
import { formatMoney } from "@/lib/format";

import type { StorefrontDish } from "@/features/menu/lib/storefrontCatalog";

const SIZES = "(max-width: 760px) 100vw, (max-width: 1080px) 50vw, 25vw";

export function DishCard({
  dish,
  query = "",
  index = 0,
}: {
  dish: StorefrontDish;
  /** Words to highlight from the menu search. */
  query?: string;
  index?: number;
}) {
  return (
    <article id={SITE_ANCHOR.dish(dish.id)} className="dish-card">
      <MaskImage
        src={dish.imageUrl}
        alt={`Minh họa ${dish.name}`}
        sizes={SIZES}
        delayMs={index * 120}
        className="media dish-card-placeholder"
        fallback={<BowlIcon size={40} />}
      />
      <Reveal
        variant="up"
        delayMs={index * 120 + 500}
        className="dish-card-body"
      >
        <h4>
          <HighlightText text={dish.name} query={query} />
        </h4>
        <p className="text-soft text-small flex-1">{dish.description}</p>
        <span className="price">
          {formatMoney(dish.price)} <small>/ bàn</small>
        </span>
      </Reveal>
    </article>
  );
}
