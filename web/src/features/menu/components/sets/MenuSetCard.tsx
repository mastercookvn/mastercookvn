import { MaskImage } from "@/components/motion/MaskImage";
import { Reveal } from "@/components/motion/Reveal";
import { HighlightText } from "@/components/ui/HighlightText";
import { BUSINESS_RULES } from "@/constants/settings";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
import { formatMoney } from "@/lib/format";

import {
  coursesOf,
  menuSetImageUrl,
  type StorefrontCategory,
  type StorefrontMenuSet,
} from "@/features/menu/lib/storefrontCatalog";

import { ChooseSetButton } from "./ChooseSetButton";
import { MenuSetDetailsDialog } from "./MenuSetDetailsDialog";

export function MenuSetCard({
  set,
  categories,
  query = "",
  index = 0,
}: {
  set: StorefrontMenuSet;
  categories: readonly StorefrontCategory[];
  /** Words to highlight from the menu search. */
  query?: string;
  index?: number;
}) {
  return (
    <article id={SITE_ANCHOR.menuSet(set.id)} className="set-card">
      <MaskImage
        src={menuSetImageUrl(set)}
        alt={`Minh họa ${set.name}`}
        sizes="(max-width: 760px) 100vw, (max-width: 1080px) 50vw, 33vw"
        delayMs={index * 120}
      />
      <Reveal
        variant="up"
        delayMs={index * 120 + 500}
        className="set-card-head"
      >
        <h3>
          <HighlightText text={set.name} query={query} />
        </h3>
        <div className="set-card-price">{formatMoney(set.price)}</div>
        <small>
          Bàn {BUSINESS_RULES.guestsPerStandardTable} người ·{" "}
          {set.dishes.length} món
        </small>
      </Reveal>
      <Reveal
        variant="up"
        delayMs={index * 120 + 620}
        className="set-card-body"
      >
        <ul>
          {set.dishes.map((dish) => (
            <li key={dish.id}>
              <HighlightText text={dish.name} query={query} />
            </li>
          ))}
        </ul>
        <p className="text-soft text-small flex-1">{set.description}</p>
        <div className="set-card-actions">
          <MenuSetDetailsDialog
            set={set}
            courses={coursesOf(set.dishes, categories)}
          />
          <ChooseSetButton setId={set.id} />
        </div>
      </Reveal>
    </article>
  );
}
