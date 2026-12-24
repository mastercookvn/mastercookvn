"use client";

import { ButtonLink } from "@/components/ui/ButtonLink";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { num } from "@/components/ui/tableColumns";
import { ROUTES } from "@/constants/routes";
import {
  ADDENDUM_STATUS,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { formatInstant } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { mealLabel, useContractViews } from "../../lib/contractView";

export function ReceivableQueueTable() {
  const rows = useContractViews().flatMap((view) => {
    const base = {
      number: view.contract.number,
      customer: view.order?.customerName ?? "",
      href: `${ROUTES.workspaceContract(view.contract.number)}?tab=payment`,
    };
    const deposit =
      view.contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit &&
      view.required > view.paid
        ? [
            {
              ...base,
              kind: "Đặt cọc",
              amount: view.required - view.paid,
              due: formatInstant(view.contract.depositDeadline),
            },
          ]
        : [];
    const extra = view.addenda
      .filter(
        (addendum) => addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
      )
      .map((addendum) => ({
        ...base,
        kind: `Cọc thêm theo phụ lục ${addendum.number}`,
        amount: addendum.extraDeposit,
        due: "Trước khi áp dụng phụ lục",
      }));
    const balances = view.settlements
      .filter((settlement) => !settlement.closed && settlement.balance > 0)
      .filter(
        (settlement) =>
          settlement.meal.status === MEAL_STATUS.AwaitingSettlement
      )
      .map((settlement) => ({
        ...base,
        kind: `Còn lại của ${mealLabel(settlement.meal)}`,
        amount: settlement.balance,
        due: "Trước khi đóng bữa",
      }));
    return [...deposit, ...extra, ...balances];
  });

  return (
    <>
      <PanelHeader
        title="Khoản cần thu"
        count={rows.length}
        actions={
          <ExportButton
            title="Danh sách khoản cần thu"
            columns={[
              "Số hợp đồng",
              "Khách hàng",
              "Khoản thu",
              "Số tiền cần thu (đồng)",
              "Hạn thu",
            ]}
            rows={rows.map((row) => [
              row.number,
              row.customer,
              row.kind,
              row.amount,
              row.due,
            ])}
          />
        }
      />
      <DataTable
        columns={["Hợp đồng", "Khách", "Khoản", num("Cần thu"), "Hạn", ""]}
        rows={rows.map((row) => [
          <span key="number" className="font-medium">
            {row.number}
          </span>,
          row.customer,
          row.kind,
          formatMoney(row.amount),
          row.due,
          <ButtonLink key="open" href={row.href} size="sm">
            Mở
          </ButtonLink>,
        ])}
      />
    </>
  );
}
