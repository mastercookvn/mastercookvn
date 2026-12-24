"use client";

import { useState } from "react";

import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { FilterSelect } from "@/components/ui/FilterSelect";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { num } from "@/components/ui/tableColumns";
import { CONTRACT_STATUS_META } from "@/constants/labels";
import { ROUTES } from "@/constants/routes";
import { CONTRACT_STATUS, type ContractStatus } from "@/constants/statuses";
import { formatInstant } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { useContractViews } from "../../lib/contractView";

const ALL_CONTRACTS = "ALL";

type ContractFilter = ContractStatus | typeof ALL_CONTRACTS;

const FILTERS: ContractFilter[] = [
  ALL_CONTRACTS,
  ...Object.values(CONTRACT_STATUS),
];

export function ContractTable() {
  const [filter, setFilter] = useState<ContractFilter>(ALL_CONTRACTS);
  const contracts = useContractViews().map((view) => ({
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
  const rows = contracts.filter(
    (row) => filter === ALL_CONTRACTS || row.status === filter
  );

  return (
    <DataTable
      label="Danh sách hợp đồng"
      alwaysShowSearch
      searchPlaceholder="Tìm số hợp đồng, tên khách"
      emptyText="Không có hợp đồng nào ở trạng thái này."
      resetKey={filter}
      filters={
        <FilterSelect
          label="Lọc theo trạng thái hợp đồng"
          options={FILTERS.map((option) => ({
            value: option,
            label:
              option === ALL_CONTRACTS
                ? "Tất cả trạng thái"
                : CONTRACT_STATUS_META[option].label,
            count:
              option === ALL_CONTRACTS
                ? contracts.length
                : contracts.filter((row) => row.status === option).length,
          }))}
          value={filter}
          onChange={setFilter}
        />
      }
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
  );
}
