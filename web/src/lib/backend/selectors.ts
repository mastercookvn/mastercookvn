// Read-side rules shared by the store actions and the screens.
import {
  ADDENDUM_STATUS,
  EQUIPMENT_ISSUE_STATUS,
  MEAL_STATUS,
  PAYMENT_KIND,
  PAYMENT_STATUS,
  SETTLEMENT_STAGE,
  type SettlementStage,
} from "@/constants/statuses";
import type { DemoState } from "@/lib/demoStore";

import {
  countCompensation,
  requiredDepositFor,
  settlementBalance,
} from "./rules";
import type { Contract, Meal } from "./types";

type State = Pick<
  DemoState,
  | "orders"
  | "meals"
  | "contracts"
  | "confirmations"
  | "transactions"
  | "cancellations"
  | "settlements"
  | "settlementViews"
  | "issues"
  | "countReports"
  | "addenda"
  | "businessSettings"
>;

export const mealsOfOrder = (state: State, orderId: string) =>
  state.meals.filter((meal) => meal.orderId === orderId);

export const contractOfOrder = (state: State, orderId: string) =>
  state.contracts.find((contract) => contract.orderId === orderId) ?? null;

export const orderOfContract = (state: State, contract: Contract) =>
  state.orders.find((order) => order.id === contract.orderId) ?? null;

export const mealsOfContract = (state: State, contract: Contract) =>
  mealsOfOrder(state, contract.orderId);

export const contractOfMeal = (state: State, meal: Meal) =>
  contractOfOrder(state, meal.orderId);

/** The settings a contract was issued under; current settings before it is issued. */
export const termsOf = (state: State, contract: Contract | null) =>
  contract?.terms ?? state.businessSettings.values;

const allocated = (state: State, mealId: string, kind: string) =>
  state.transactions
    .filter(
      (transaction) =>
        transaction.kind === kind &&
        transaction.status === PAYMENT_STATUS.Succeeded
    )
    .flatMap((transaction) => transaction.allocations)
    .filter((allocation) => allocation.mealId === mealId)
    .reduce((sum, allocation) => sum + allocation.amount, 0);

export const mealPaid = (state: State, mealId: string) =>
  allocated(state, mealId, PAYMENT_KIND.Payment);

export const mealRefunded = (state: State, mealId: string) =>
  allocated(state, mealId, PAYMENT_KIND.Refund);

export const contractPaid = (state: State, contract: Contract) =>
  mealsOfContract(state, contract).reduce(
    (sum, meal) => sum + mealPaid(state, meal.id),
    0
  );

export const isLiveMeal = (meal: Meal) => meal.status !== MEAL_STATUS.Cancelled;

export const contractValue = (state: State, contract: Contract) =>
  mealsOfContract(state, contract)
    .filter(isLiveMeal)
    .reduce((sum, meal) => sum + meal.price.total, 0);

/** BR08: TS02 of every meal still to be served. */
export const requiredDeposit = (state: State, contract: Contract) =>
  contract.requiredDeposit ??
  mealsOfContract(state, contract)
    .filter(isLiveMeal)
    .reduce(
      (sum, meal) =>
        sum + requiredDepositFor(meal.price.total, termsOf(state, contract)),
      0
    );

export const contractConfirmation = (state: State, contract: Contract) =>
  state.confirmations.find(
    (confirmation) => confirmation.contractId === contract.id
  ) ?? null;

export const cancellationOf = (state: State, mealId: string) =>
  state.cancellations.find((item) => item.mealId === mealId) ?? null;

export const issueOf = (state: State, mealId: string) =>
  state.issues.find((issue) => issue.mealId === mealId) ?? null;

export const countReportOf = (state: State, mealId: string) =>
  state.countReports.find((report) => report.mealId === mealId) ?? null;

export const pendingAddendumOf = (state: State, mealId: string) =>
  state.addenda.find(
    (addendum) =>
      addendum.mealId === mealId &&
      (addendum.status === ADDENDUM_STATUS.Pending ||
        addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit)
  ) ?? null;

/** True while issued equipment still waits for its count. */
export const awaitsCount = (state: State, mealId: string) =>
  issueOf(state, mealId)?.status === EQUIPMENT_ISSUE_STATUS.Issued;

/** BR11, UC-HD-08: one meal's money, from successful transactions only. */
export function settlementOf(state: State, meal: Meal) {
  const cancellation = cancellationOf(state, meal.id);
  const report = countReportOf(state, meal.id);
  const server = state.settlementViews[meal.id];
  const compensation =
    server?.compensation ?? (report ? countCompensation(report.lines) : 0);
  const cancelled = meal.status === MEAL_STATUS.Cancelled;
  const obligation = cancelled ? (cancellation?.retained ?? 0) : null;
  const payable =
    server?.payable ?? (obligation ?? meal.price.total) + compensation;
  const paid = server?.paid ?? mealPaid(state, meal.id);
  const refunded = server?.refunded ?? mealRefunded(state, meal.id);
  const balance =
    server?.balance ?? settlementBalance({ payable, paid, refunded });
  const closed = state.settlements.some(
    (settlement) => settlement.mealId === meal.id
  );
  const stage: SettlementStage = closed
    ? SETTLEMENT_STAGE.Closed
    : balance > 0
      ? SETTLEMENT_STAGE.Due
      : balance < 0
        ? SETTLEMENT_STAGE.RefundDue
        : SETTLEMENT_STAGE.Balanced;
  return {
    meal,
    currentValue: meal.price.total,
    compensation,
    obligation,
    payable,
    paid,
    refunded,
    balance,
    closed,
    stage,
  };
}

export type Settlement = ReturnType<typeof settlementOf>;

/** Meals whose settlement is open now: served and awaiting it, or cancelled with money left. */
export const isSettlementOpen = (state: State, meal: Meal) => {
  const settlement = settlementOf(state, meal);
  if (settlement.closed) return false;
  if (meal.status === MEAL_STATUS.AwaitingSettlement) return true;
  return meal.status === MEAL_STATUS.Cancelled && settlement.balance !== 0;
};
