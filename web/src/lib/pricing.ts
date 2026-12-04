// BR formulas from section 9, for display. The backend is authoritative.
import type { BusinessSettings } from "@/constants/settings";
import { roundMoney } from "@/lib/backend/rules";

/** Weight of a purchase made this many days before the month starts (BR05). */
const purchaseWeight = (daysBeforeMonthStart: number) =>
  daysBeforeMonthStart < 1 || daysBeforeMonthStart > 30
    ? 0
    : daysBeforeMonthStart <= 10
      ? 2
      : 1.5;

/** BR05: null when the 30 days before the month have no purchase, so the price stays. */
export function proposedIngredientPrice(
  purchases: { quantity: number; price: number; daysBeforeMonthStart: number }[]
): number | null {
  const value = purchases.reduce(
    (sum, row) =>
      sum + row.quantity * row.price * purchaseWeight(row.daysBeforeMonthStart),
    0
  );
  const weight = purchases.reduce(
    (sum, row) => sum + row.quantity * purchaseWeight(row.daysBeforeMonthStart),
    0
  );
  return weight === 0 ? null : value / weight;
}

export type RecipeLine = { ingredient: string; quantity: number };

/** BR04: Σ(định lượng × giá nguyên liệu hiện hành) for one standard table. */
export function recipeCost(
  lines: RecipeLine[],
  prices: { name: string; price: number }[]
): number {
  return lines.reduce(
    (sum, line) =>
      sum +
      line.quantity *
        (prices.find((ingredient) => ingredient.name === line.ingredient)
          ?.price ?? 0),
    0
  );
}

/** BR04: suggested price = cost / target food cost, rounded by TS26. */
export function suggestedDishPrice(
  cost: number,
  settings: Pick<BusinessSettings, "targetFoodCost" | "moneyRoundingUnit">
): number {
  return settings.targetFoodCost > 0
    ? roundMoney(cost / settings.targetFoodCost, settings)
    : 0;
}
