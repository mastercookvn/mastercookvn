"use client";

import {
  MEAL_STATUS,
  PAYMENT_KIND,
  PAYMENT_PURPOSE,
  PAYMENT_STATUS,
  type PaymentPurpose,
} from "@/constants/statuses";
import { formatInstantDate } from "@/lib/backend/rules";
import {
  cancellationOf,
  contractConfirmation,
  contractValue,
  mealsOfContract,
  orderOfContract,
  requiredDeposit,
  settlementOf,
  termsOf,
} from "@/lib/backend/selectors";
import type { Contract, Meal } from "@/lib/backend/types";
import { useDemoLoaded, useDemoState, type DemoState } from "@/lib/demoStore";

/** Everything the contract screens show, derived from the stored records. */
export function contractView(state: DemoState, contract: Contract) {
  const meals = mealsOfContract(state, contract);
  const transactions = state.transactions.filter(
    (transaction) => transaction.contractId === contract.id
  );
  const succeeded = transactions.filter(
    (transaction) => transaction.status === PAYMENT_STATUS.Succeeded
  );
  const paid = succeeded
    .filter((transaction) => transaction.kind === PAYMENT_KIND.Payment)
    .reduce((sum, transaction) => sum + transaction.amount, 0);
  const refunded = succeeded
    .filter((transaction) => transaction.kind === PAYMENT_KIND.Refund)
    .reduce((sum, transaction) => sum + transaction.amount, 0);
  return {
    contract,
    order: orderOfContract(state, contract),
    meals,
    liveMeals: meals.filter((meal) => meal.status !== MEAL_STATUS.Cancelled),
    confirmation: contractConfirmation(state, contract),
    transactions,
    addenda: state.addenda.filter(
      (addendum) => addendum.contractId === contract.id
    ),
    cancellations: meals.flatMap((meal) => {
      const cancellation = cancellationOf(state, meal.id);
      return cancellation ? [{ meal, cancellation }] : [];
    }),
    settlements: meals.map((meal) => settlementOf(state, meal)),
    value: contractValue(state, contract),
    required: requiredDeposit(state, contract),
    terms: termsOf(state, contract),
    paid,
    refunded,
  };
}

export type ContractView = ReturnType<typeof contractView>;

export function useContractView(number: string) {
  const state = useDemoState((current) => current);
  const loaded = useDemoLoaded();
  const contract = state.contracts.find((item) => item.number === number);
  return {
    loaded,
    state,
    view: contract ? contractView(state, contract) : null,
  };
}

export function useContractViews() {
  const state = useDemoState((current) => current);
  return [...state.contracts]
    .reverse()
    .map((contract) => contractView(state, contract));
}

export const mealLabel = (meal: Meal) =>
  `${meal.name || meal.eventType} · ${formatInstantDate(meal.startsAt)}`;

export const PURPOSE_LABEL: Record<PaymentPurpose, string> = {
  [PAYMENT_PURPOSE.Deposit]: "Đặt cọc",
  [PAYMENT_PURPOSE.ExtraDeposit]: "Cọc thêm theo phụ lục",
  [PAYMENT_PURPOSE.Settlement]: "Thanh toán còn lại",
  [PAYMENT_PURPOSE.Refund]: "Hoàn tiền",
};
