// BR formulas from section 9, for display. The backend is authoritative.
import type { BusinessSettings } from "@/constants/settings";
import { roundMoney } from "@/lib/backend/rules";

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
