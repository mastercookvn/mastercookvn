"use client";

import { CheckIcon } from "@/components/icons";
import { formatMoney } from "@/lib/format";
import { useDemoState } from "@/lib/demoStore";
import { cn } from "@/lib/utils";
import { menuSetPriceFrom } from "@/models/catalog";

/** UC-DT-01: sets as cards with their price per table, so they compare at a glance. */
export function MenuSetSelect({
  id,
  value,
  onChange,
}: {
  id: string;
  value: string;
  onChange: (value: string) => void;
}) {
  const menuSets = useDemoState((state) => state.menuSets);
  const dishes = useDemoState((state) => state.dishes);
  const choices = menuSets.filter(
    (set) => set.active !== false || set.id === value
  );

  if (!choices.length) {
    return (
      <p className="text-small text-soft">
        Hiện chưa có set thực đơn. Bạn có thể chọn “Tự chọn món”.
      </p>
    );
  }

  return (
    <fieldset className="set-choices">
      <legend className="field-legend">Set thực đơn</legend>
      {choices.map((set) => {
        const selected = set.id === value;
        const stopped = set.active === false;
        return (
          <label
            key={set.id}
            className={cn(
              "set-choice",
              selected && "is-selected",
              stopped && "is-stopped"
            )}
          >
            <input
              type="radio"
              className="visually-hidden"
              name={id}
              value={set.id}
              checked={selected}
              disabled={stopped && !selected}
              onChange={() => onChange(set.id)}
            />
            <span className="set-choice-text">
              <b>{set.name}</b>
              <small>
                {set.dishIds.length} món
                {set.suitableFor ? ` · ${set.suitableFor}` : ""}
                {stopped ? " · tạm ngưng" : ""}
              </small>
            </span>
            <span className="set-choice-price tabular-nums">
              {formatMoney(menuSetPriceFrom(set, dishes))}
              <small>/bàn</small>
            </span>
            {selected ? (
              <CheckIcon size={18} className="set-choice-check" />
            ) : null}
          </label>
        );
      })}
    </fieldset>
  );
}
