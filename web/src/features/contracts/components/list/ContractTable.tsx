"use client";

import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { num } from "@/components/ui/tableColumns";
import { CONTRACT_STATUS_META } from "@/constants/labels";
import { ROUTES } from "@/constants/routes";
import { CONTRACT_STATUS } from "@/constants/statuses";
import { formatInstant } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { useContractViews } from "../../lib/contractView";

export function ContractTable() {
  const rows = useContractViews().map((view) => ({
    number: view.contract.number,
    customer: view.order?.customerName ?? "",
    value: view.value,
    paid: view.paid - view.refunded,
    deadline:
      view.contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit
        ? formatInstant(view.contract.depositDeadline)
        : "—",
    status: view.contract.status,
  }));

  return (
    <>
      <PanelHeader
        title="Tất cả hợp đồng"
        count={rows.length}
        actions={
          <ExportButton
            title="Danh sách hợp đồng"
            columns={[
              "Số hợp đồng",
              "Khách hàng",
              "Giá trị hợp đồng (đồng)",
              "Đã thu sau hoàn (đồng)",
              "Hạn đặt cọc",
              "Trạng thái",
            ]}
            rows={rows.map((row) => [
              row.number,
              row.customer,
              row.value,
              row.paid,
              row.deadline,
              CONTRACT_STATUS_META[row.status].label,
            ])}
          />
        }
      />
      <DataTable
        columns={[
          "Số hợp đồng",
          "Khách",
          num("Giá trị"),
          num("Đã thu ròng"),
          "Hạn cọc",
          "Trạng thái",
        ]}
        rows={rows.map((row) => [
          <span key="number" className="text-code">
            {row.number}
          </span>,
          row.customer,
          formatMoney(row.value),
          formatMoney(row.paid),
          row.deadline,
          <StatusBadge key="status" domain="contract" status={row.status} />,
        ])}
        rowActions={rows.map((row) => ({
          href: ROUTES.workspaceContract(row.number),
        }))}
      />
    </>
  );
}
