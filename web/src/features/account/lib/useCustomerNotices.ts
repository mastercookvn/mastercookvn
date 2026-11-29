"use client";

import { ROUTES } from "@/constants/routes";
import {
  ADDENDUM_STATUS,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { countCompensation, formatInstant } from "@/lib/backend/rules";
import { settlementOf } from "@/lib/backend/selectors";
import { formatMoney } from "@/lib/format";
import { useDemoState } from "@/lib/demoStore";
import { toLocalPhone } from "@/lib/validation";

import { mealLabel } from "@/features/contracts/lib/contractView";

export type CustomerNotice = {
  id: string;
  tone: "wait" | "info" | "good";
  message: string;
  href: string;
  actionLabel: string;
};

/** In-app only: Zalo, SMS and email reminders are out of scope. */
export function useCustomerNotices(phone: string): CustomerNotice[] {
  const state = useDemoState((current) => current);
  const orderIds = new Set(
    state.orders
      .filter(
        (order) => toLocalPhone(order.customerPhone) === toLocalPhone(phone)
      )
      .map((order) => order.id)
  );

  return state.contracts
    .filter((contract) => orderIds.has(contract.orderId))
    .flatMap((contract) => {
      const href = ROUTES.contract(contract.number);
      const meals = state.meals.filter(
        (meal) => meal.orderId === contract.orderId
      );
      const notices: CustomerNotice[] = [];
      if (contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit) {
        notices.push({
          id: `deposit-${contract.id}`,
          tone: "wait",
          message: `Hợp đồng đã sẵn sàng. Vui lòng đồng ý và đặt cọc trước ${formatInstant(contract.depositDeadline)}.`,
          href,
          actionLabel: "Đồng ý và đặt cọc",
        });
      }
      for (const addendum of state.addenda) {
        if (
          addendum.contractId === contract.id &&
          (addendum.status === ADDENDUM_STATUS.Pending ||
            addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit)
        ) {
          notices.push({
            id: `addendum-${addendum.id}`,
            tone: "wait",
            message: "Có một thay đổi bữa tiệc đang chờ bạn đồng ý.",
            href: `${href}?tab=addendum`,
            actionLabel: "Xem thay đổi",
          });
        }
      }
      for (const meal of meals) {
        const report = state.countReports.find(
          (item) => item.mealId === meal.id
        );
        const compensation = report ? countCompensation(report.lines) : 0;
        if (report && compensation > 0) {
          notices.push({
            id: `count-${meal.id}`,
            tone: "info",
            message: `Sau bữa ${mealLabel(meal)}, phí bồi thường dụng cụ ${formatMoney(compensation)} được cộng vào lần thanh toán cuối.`,
            href: `${href}?tab=balance`,
            actionLabel: "Xem chi tiết",
          });
        }
        const settlement = settlementOf(state, meal);
        if (
          meal.status === MEAL_STATUS.AwaitingSettlement &&
          settlement.balance > 0
        ) {
          notices.push({
            id: `balance-${meal.id}`,
            tone: "info",
            message: `Bữa ${mealLabel(meal)} đã xong. Bạn còn cần thanh toán ${formatMoney(settlement.balance)}.`,
            href: `${href}?tab=balance`,
            actionLabel: "Xem và thanh toán",
          });
        }
      }
      return notices;
    });
}
