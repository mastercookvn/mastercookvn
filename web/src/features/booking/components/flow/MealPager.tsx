"use client";

import { useRef, type KeyboardEvent, type ReactNode } from "react";

import { ChevronIcon, ChevronLeftIcon } from "@/components/icons";
import { cn } from "@/lib/utils";

import { useMealPager } from "@/features/booking/lib/mealPager";

/**
 * One meal at a time, like turning the pages of a book. `invalid` marks the
 * meals whose page still has something to fix.
 */
export function MealPager({
  count,
  invalid = [],
  children,
}: {
  count: number;
  invalid?: boolean[];
  /** The page of one meal. */
  children: (index: number) => ReactNode;
}) {
  const { active, last, turn, goTo, settle } = useMealPager(count);
  const tabs = useRef<(HTMLButtonElement | null)[]>([]);

  if (count === 0) return null;

  const turnTo = (index: number) => {
    if (index < 0 || index > last || index === active) return;
    goTo(index);
    tabs.current[index]?.focus({ preventScroll: true });
  };

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const step = { ArrowRight: 1, ArrowLeft: -1 }[event.key];
    if (step === undefined) return;
    event.preventDefault();
    turnTo(active + step);
  };

  return (
    <div className="meal-pager">
      {count > 1 ? (
        <nav className="meal-pager-bar" aria-label="Các bữa trong tiệc">
          <button
            type="button"
            className="meal-pager-arrow"
            aria-label="Bữa trước"
            disabled={active === 0}
            onClick={() => turnTo(active - 1)}
          >
            <ChevronLeftIcon size={18} />
          </button>
          <div
            className="meal-pager-tabs"
            role="tablist"
            aria-label="Chọn bữa"
            onKeyDown={onKeyDown}
          >
            {Array.from({ length: count }, (_, index) => (
              <button
                key={index}
                ref={(node) => {
                  tabs.current[index] = node;
                }}
                type="button"
                role="tab"
                aria-selected={index === active}
                tabIndex={index === active ? 0 : -1}
                className={cn(
                  "meal-pager-tab",
                  index === active && "is-active",
                  invalid[index] && "is-invalid"
                )}
                onClick={() => turnTo(index)}
              >
                Bữa {index + 1}
                {invalid[index] ? (
                  <span className="sr-only"> (cần bổ sung)</span>
                ) : null}
              </button>
            ))}
          </div>
          <button
            type="button"
            className="meal-pager-arrow"
            aria-label="Bữa sau"
            disabled={active === last}
            onClick={() => turnTo(active + 1)}
          >
            <ChevronIcon size={18} />
          </button>
        </nav>
      ) : null}
      <div
        key={active}
        className={cn("meal-pager-page", turn && `is-turning-${turn}`)}
        role="tabpanel"
        aria-label={`Bữa ${active + 1} trên ${count}`}
        onAnimationEnd={(event) => {
          if (event.target === event.currentTarget) settle();
        }}
      >
        {children(active)}
      </div>
    </div>
  );
}
