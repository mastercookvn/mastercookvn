"use client";

import type { ReactNode } from "react";

import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatDayMonthYear, formatMoney } from "@/lib/format";

import type { EquipmentPurchaseView } from "../../lib/useEquipment";

export function SavedEquipmentPurchases({
  purchases,
  actions,
}: {
  purchases: EquipmentPurchaseView[];
  actions: ReactNode;
}) {
  const hasNotes = purchases.some((purchase) => purchase.notes);

  return (
    <DataTable
      label="Phiếu nhập mua dụng cụ"
      searchPlaceholder="Tìm mã phiếu, nhà cung cấp, dụng cụ"
      emptyText="Chưa có phiếu nhập dụng cụ. Bấm “Tạo phiếu nhập” để ghi phiếu đầu tiên."
      actions={actions}
      columns={[
        "Mã phiếu",
        "Ngày",
        "Nhà cung cấp",
        "Dụng cụ",
        num("Tổng"),
        ...(hasNotes ? ["Ghi chú"] : []),
      ]}
      rows={purchases.map((purchase) => [
        <span key="code" className="text-code">
          {purchase.code}
        </span>,
        formatDayMonthYear(new Date(purchase.enteredAt ?? "")),
        purchase.supplierName ?? "",
        (purchase.lines ?? [])
          .map(
            (line) =>
              `${line.nameSnapshot} ×${line.quantity} ${line.unitSnapshot}`
          )
          .join(", "),
        formatMoney(purchase.total ?? 0),
        ...(hasNotes ? [purchase.notes ?? ""] : []),
      ])}
    />
  );
}
