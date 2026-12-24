"use client";

import type { ReactNode } from "react";

import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatDayMonthYear, formatMoney } from "@/lib/format";

import type { IngredientPurchaseView } from "../../lib/useInventory";

export function SavedPurchasesTable({
  purchases,
  filters,
  actions,
  emptyText,
  selectedId,
  onSelect,
}: {
  purchases: IngredientPurchaseView[];
  filters: ReactNode;
  actions: ReactNode;
  emptyText: string;
  selectedId: string | null;
  onSelect: (purchaseId: string) => void;
}) {
  return (
    <DataTable
      label="Phiếu nhập nguyên liệu"
      searchPlaceholder="Tìm mã phiếu, nhà cung cấp"
      hint="Phiếu nhập không gắn với bữa tiệc. Tháng đã chốt không ghi hoặc sửa phiếu được."
      filters={filters}
      actions={actions}
      emptyText={emptyText}
      columns={[
        "Mã phiếu",
        "Ngày",
        "Nhà cung cấp",
        num("Số dòng"),
        "Lệch giá",
        num("Tổng"),
      ]}
      rowActions={purchases.map((purchase) => ({
        onSelect: () => onSelect(purchase.id ?? ""),
        selected: purchase.id === selectedId,
      }))}
      rows={purchases.map((purchase) => {
        const deviations = (purchase.lines ?? []).filter(
          (line) => line.differsFromCurrentPrice
        ).length;
        return [
          <span key="code" className="text-code">
            {purchase.code}
          </span>,
          formatDayMonthYear(new Date(purchase.enteredAt ?? "")),
          purchase.supplierName ?? "",
          purchase.lines?.length ?? 0,
          deviations > 0 ? (
            <Badge key="deviation" tone="wait">
              {deviations} dòng
            </Badge>
          ) : (
            <span key="deviation" className="text-soft text-small">
              Không
            </span>
          ),
          formatMoney(purchase.totalAmount ?? 0),
        ];
      })}
    />
  );
}
