"use client";

import { DataTable } from "@/components/ui/DataTable";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { num } from "@/components/ui/tableColumns";
import { CANCELLATION_REASON, MEAL_STATUS } from "@/constants/statuses";
import { formatMoney } from "@/lib/format";

import { mealLabel, useContractViews } from "../../lib/contractView";

import { RecordRefundDialog } from "./RecordRefundDialog";

/** UC-HD-07: refund obligations from cancellations, overpaid settlements and late money. */
export function RefundQueueTable() {
  const rows = useContractViews().flatMap((view) =>
    view.settlements
      .filter((settlement) => !settlement.closed && settlement.balance < 0)
      .map((settlement) => {
        const cancellation = view.cancellations.find(
          (item) => item.meal.id === settlement.meal.id
        )?.cancellation;
        return {
          contractId: view.contract.id,
          number: view.contract.number,
          meal: settlement.meal,
          source: cancellation
            ? cancellation.reason === CANCELLATION_REASON.NoShow
              ? "Khách vắng mặt"
              : "Hủy bữa"
            : settlement.meal.status === MEAL_STATUS.Cancelled
              ? "Tiền về sau khi hợp đồng hết hạn"
              : "Quyết toán dư",
          refunded: settlement.refunded,
          remaining: -settlement.balance,
        };
      })
  );

  return (
    <>
      <PanelHeader title="Khoản phải hoàn" count={rows.length} />
      <DataTable
        columns={[
          "Hợp đồng",
          "Bữa",
          "Nguồn phát sinh",
          num("Đã hoàn"),
          num("Còn phải hoàn"),
          "",
        ]}
        rows={rows.map((row) => [
          <span key="number" className="text-code">
            {row.number}
          </span>,
          mealLabel(row.meal),
          row.source,
          formatMoney(row.refunded),
          formatMoney(row.remaining),
          <RecordRefundDialog
            key="action"
            contractId={row.contractId}
            mealId={row.meal.id}
            remaining={row.remaining}
          />,
        ])}
      />
      <p className="text-soft text-small">
        Hoàn nhiều lần được, mỗi lần một giao dịch mới kèm biên nhận. Khoản tự
        đóng khi đã hoàn đủ.
      </p>
    </>
  );
}
