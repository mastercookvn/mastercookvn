"use client";

import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { num } from "@/components/ui/tableColumns";
import { formatDayMonthYear, formatMoney } from "@/lib/format";

import type { EquipmentPurchaseView } from "../../lib/useEquipment";

export function SavedEquipmentPurchases({
  purchases,
}: {
  purchases: EquipmentPurchaseView[];
}) {
  if (purchases.length === 0) {
    return (
      <EmptyState>
        Chưa có phiếu nhập dụng cụ. Bấm “Tạo phiếu nhập” để ghi phiếu đầu tiên.
      </EmptyState>
    );
  }

  return (
    <DataTable
      columns={[
        "Mã phiếu",
        "Ngày",
        "Nhà cung cấp",
        "Dụng cụ",
        num("Tổng"),
        "Ghi chú",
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
        purchase.notes ? (
          purchase.notes
        ) : (
          <span key="notes" className="text-soft">
            Không có
          </span>
        ),
      ])}
    />
  );
}
