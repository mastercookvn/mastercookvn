import {
  MEAL_STATUS,
  PAYMENT_PURPOSE,
  type PaymentPurpose,
} from "@/constants/statuses";
import type { DemoState } from "@/lib/demoStore";

import { mealsOfContract, settlementOf } from "./selectors";
import type { Contract, PaymentAllocation } from "./types";

/** Splits whole dong by weight; the last share takes the rounding remainder. */
function splitByWeight(
  amount: number,
  weights: { mealId: string; weight: number }[]
): PaymentAllocation[] {
  const total = weights.reduce((sum, item) => sum + item.weight, 0);
  let left = amount;
  return weights.map((item, index) => {
    const share =
      index === weights.length - 1
        ? left
        : Math.floor(total ? (amount * item.weight) / total : 0);
    left -= share;
    return { mealId: item.mealId, amount: share };
  });
}

/** The split a manual payment starts from; the accountant may change it. */
export function proposeAllocation(
  state: DemoState,
  contract: Contract,
  purpose: PaymentPurpose,
  amount: number,
  mealId: string | null
): PaymentAllocation[] {
  if (mealId) return [{ mealId, amount }];
  const meals = mealsOfContract(state, contract).filter(
    (meal) => meal.status !== MEAL_STATUS.Cancelled
  );
  return splitByWeight(
    amount,
    meals.map((meal) => ({
      mealId: meal.id,
      weight:
        purpose === PAYMENT_PURPOSE.Settlement
          ? Math.max(settlementOf(state, meal).balance, 0)
          : meal.price.total,
    }))
  );
}
