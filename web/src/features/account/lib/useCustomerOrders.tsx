"use client";

import Link from "next/link";
import type { ReactNode } from "react";

import { StarIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { buttonVariants } from "@/components/ui/buttonVariants";
import { ROUTES } from "@/constants/routes";
import {
  CONTRACT_STATUS,
  MEAL_STATUS,
  ORDER_STATUS,
} from "@/constants/statuses";
import { withdrawOrder } from "@/lib/backend/actions";
import { dispatch } from "@/lib/backend/client";
import { formatInstant, formatInstantDate } from "@/lib/backend/rules";
import {
  contractOfOrder,
  mealsOfOrder,
  settlementOf,
} from "@/lib/backend/selectors";
import type { Order } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";
import { useDemoState, type DemoState } from "@/lib/demoStore";
import { toLocalPhone } from "@/lib/validation";

import { contractView } from "@/features/contracts/lib/contractView";

export const ORDER_GROUP = {
  Open: "open",
  Done: "done",
} as const;

export type OrderGroup = (typeof ORDER_GROUP)[keyof typeof ORDER_GROUP];

export type CustomerOrder = {
  orderCode: string;
  contractNumber: string | null;
  /** Phone the order was placed with. */
  phone: string;
  eventType: string;
  mealNames: string[];
  dates: string[];
  total: number;
  group: OrderGroup;
  badge: ReactNode;
  note?: string;
  accent: string;
  actions: ReactNode;
};

const normalize = (text: string) =>
  text.normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/đ/g, "d").toLowerCase();

/** Matches a code, a meal name, an event type or a date the customer remembers. */
export function matchesOrder(order: CustomerOrder, query: string) {
  const needle = normalize(query.trim()).replaceAll(" ", "");
  if (needle === "") return true;
  return normalize(
    [
      order.orderCode,
      order.contractNumber ?? "",
      order.eventType,
      ...order.mealNames,
      ...order.dates,
    ].join("|")
  )
    .replaceAll(" ", "")
    .includes(needle);
}

const link = (href: string, label: ReactNode, primary = false) => (
  <Link
    href={href}
    className={buttonVariants(primary ? { variant: "primary" } : {})}
  >
    {label}
  </Link>
);

function toCustomerOrder(state: DemoState, order: Order): CustomerOrder {
  const meals = mealsOfOrder(state, order.id);
  const contract = contractOfOrder(state, order.id);
  const base = {
    orderCode: order.code,
    contractNumber: contract?.number ?? null,
    phone: order.customerPhone,
    eventType: meals[0]?.eventType ?? "",
    mealNames: meals.map((meal, index) => meal.name || `Bữa ${index + 1}`),
    dates: meals.map((meal) => formatInstantDate(meal.startsAt)),
    total: meals
      .filter((meal) => meal.status !== MEAL_STATUS.Cancelled)
      .reduce((sum, meal) => sum + meal.price.total, 0),
  };
  const submitted = `Gửi ngày ${formatInstant(order.createdAt).slice(0, 10)}`;

  if (!contract) {
    const rejected = order.status === ORDER_STATUS.Rejected;
    return {
      ...base,
      group:
        order.status === ORDER_STATUS.Pending
          ? ORDER_GROUP.Open
          : ORDER_GROUP.Done,
      badge: <StatusBadge domain="order" status={order.status} />,
      note: rejected
        ? `${submitted} · Rất tiếc, chúng tôi không nhận được tiệc này${order.rejectionReason ? `: ${order.rejectionReason}` : ""}`
        : order.status === ORDER_STATUS.Pending
          ? `${submitted} · Chúng tôi sẽ gọi để trao đổi thêm`
          : submitted,
      accent: "var(--color-wait)",
      actions:
        order.status === ORDER_STATUS.Pending ? (
          <Button
            size="sm"
            variant="text"
            onClick={() =>
              dispatch(withdrawOrder, order.id, order.customerName)
            }
          >
            Rút đơn
          </Button>
        ) : null,
    };
  }

  const view = contractView(state, contract);
  const href = ROUTES.contract(contract.number);
  const badge = <StatusBadge domain="contract" status={contract.status} />;
  const due = view.settlements.some(
    (settlement) =>
      !settlement.closed &&
      settlement.balance > 0 &&
      settlement.meal.status === MEAL_STATUS.AwaitingSettlement
  );
  const unreviewed = meals.some(
    (meal) =>
      meal.status === MEAL_STATUS.Completed &&
      !state.reviews.some((review) => review.mealId === meal.id)
  );
  const done =
    contract.status === CONTRACT_STATUS.Completed ||
    contract.status === CONTRACT_STATUS.Cancelled ||
    contract.status === CONTRACT_STATUS.Expired;
  const refundDue = meals.some((meal) => settlementOf(state, meal).balance < 0);

  return {
    ...base,
    group: done && !refundDue ? ORDER_GROUP.Done : ORDER_GROUP.Open,
    badge,
    note:
      contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit
        ? `Đồng ý và đặt cọc trước ${formatInstant(contract.depositDeadline)}`
        : refundDue
          ? "Có khoản sẽ được hoàn lại cho bạn"
          : `Đã trả ${formatMoney(view.paid - view.refunded)}`,
    accent:
      contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit || due
        ? "var(--color-gold)"
        : "var(--color-good)",
    actions: (
      <>
        {unreviewed
          ? link(
              `${href}?tab=review`,
              <>
                <StarIcon size={18} />
                Đánh giá
              </>
            )
          : null}
        {due
          ? link(`${href}?tab=balance`, "Thanh toán", true)
          : link(
              href,
              "Xem hợp đồng",
              contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit
            )}
      </>
    ),
  };
}

/** Orders of one customer phone, or of everyone for the phone-and-code lookup. */
export function useCustomerOrders(
  phone: string | null = null
): CustomerOrder[] {
  const state = useDemoState((current) => current);
  return [...state.orders]
    .reverse()
    .filter(
      (order) =>
        phone === null ||
        toLocalPhone(order.customerPhone) === toLocalPhone(phone)
    )
    .map((order) => toCustomerOrder(state, order));
}
