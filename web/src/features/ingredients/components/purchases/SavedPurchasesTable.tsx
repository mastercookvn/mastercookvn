"use client";

import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { num } from "@/components/ui/tableColumns";
import { formatDayMonthYear, formatMoney } from "@/lib/format";

import type { IngredientPurchaseView } from "../../lib/useInventory";

export function SavedPurchasesTable({
  purchases,
  emptyText,
  selectedId,
  onSelect,
}: {
  purchases: IngredientPurchaseView[];
  emptyText: string;
  selectedId: string | null;
  onSelect: (purchaseId: string) => void;
}) {
  if (purchases.length === 0) return <EmptyState>{emptyText}</EmptyState>;

  return (
    <DataTable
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
