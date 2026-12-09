"use client";

import { createContext, useContext, useState, type ReactNode } from "react";

export const PAGE_TURN = {
  Forward: "forward",
  Backward: "backward",
} as const;

export type PageTurn = (typeof PAGE_TURN)[keyof typeof PAGE_TURN];

type MealPagerState = {
  active: number;
  /** Null until the customer turns a page, so a step opens without animating. */
  turn: PageTurn | null;
};

type MealPagerValue = MealPagerState & {
  goTo: (index: number) => void;
  settle: () => void;
};

const MealPagerContext = createContext<MealPagerValue | null>(null);

/** Keeps the meal being edited across steps, so Menu opens on the meal Event left off. */
export function MealPagerProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<MealPagerState>({
    active: 0,
    turn: null,
  });

  const value: MealPagerValue = {
    ...state,
    goTo: (index) =>
      setState((current) => ({
        active: index,
        turn: index >= current.active ? PAGE_TURN.Forward : PAGE_TURN.Backward,
      })),
    settle: () => setState((current) => ({ ...current, turn: null })),
  };

  return (
    <MealPagerContext.Provider value={value}>
      {children}
    </MealPagerContext.Provider>
  );
}

export function useMealPager(mealCount: number) {
  const context = useContext(MealPagerContext);
  if (!context) throw new Error("useMealPager needs a MealPagerProvider");
  const last = Math.max(0, mealCount - 1);
  return { ...context, active: Math.min(context.active, last), last };
}
