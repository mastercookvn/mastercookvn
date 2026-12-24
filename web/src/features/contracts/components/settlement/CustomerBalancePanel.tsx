"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { Alert } from "@/components/ui/Alert";
import { EmptyState } from "@/components/ui/EmptyState";
import { MEAL_STATUS, PAYMENT_PURPOSE } from "@/constants/statuses";

import { mealLabel, type ContractView } from "../../lib/contractView";
import { PaymentCheckout } from "../payment/PaymentCheckout";

import { SettlementLines } from "./SettlementPanel";

/** UC-HD-08 4a for the customer: pay what is left of each served meal. */
export function CustomerBalancePanel({ view }: { view: ContractView }) {
  const open = view.settlements.filter(
    (settlement) =>
      !settlement.closed &&
      (settlement.meal.status === MEAL_STATUS.AwaitingSettlement ||
        settlement.balance < 0)
  );
  const { pageItems, pagination } = usePagination(open, PAGE_SIZE.MealCards);
  if (!open.length) {
    return <EmptyState>Không có khoản nào cần thanh toán.</EmptyState>;
  }

  return (
    <div>
      <div className="page-stack">
        {pageItems.map((settlement) => (
          <div key={settlement.meal.id} className="l-grid l-grid-2 items-start">
            <section className="card l-stack">
              <h3 className="card-title card-title-flush">
                {mealLabel(settlement.meal)}
              </h3>
              <SettlementLines settlement={settlement} />
            </section>
            {settlement.balance > 0 ? (
              <PaymentCheckout
                contract={view.contract}
                purpose={PAYMENT_PURPOSE.Settlement}
                mealId={settlement.meal.id}
                options={[
                  {
                    value: "balance",
                    label: "Số tiền còn lại",
                    amount: settlement.balance,
                    hint: "Vui lòng thanh toán đủ một lần.",
                  },
                ]}
              />
            ) : settlement.balance < 0 ? (
              <Alert tone="info" className="self-start">
                Bạn được hoàn lại{" "}
                {Math.abs(settlement.balance).toLocaleString("vi-VN")} đ. Chúng
                tôi sẽ chuyển trong thời gian sớm nhất.
              </Alert>
            ) : (
              <Alert tone="good" className="self-start">
                Bạn đã thanh toán đủ cho bữa này. Cảm ơn bạn!
              </Alert>
            )}
          </div>
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang khoản cần trả" />
    </div>
  );
}
