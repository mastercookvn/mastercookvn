"use client";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { num } from "@/components/ui/tableColumns";
import { formatNumber } from "@/lib/format";

import { useEquipmentStock } from "../../lib/useEquipment";

export function StockTable() {
  const { state, reload } = useEquipmentStock();

  return (
    <ApiResourceGate title="Tồn kho dụng cụ" state={state} onRetry={reload}>
      {(stock) => (
        <>
          <PanelHeader title="Tồn kho dụng cụ" count={stock.length} />
          <DataTable
            columns={[
              "Dụng cụ",
              num("Sở hữu"),
              num("Sẵn sàng"),
              num("Đang sử dụng"),
              num("Hư"),
              num("Tối thiểu"),
              "Cờ",
            ]}
            rows={stock.map((item) => [
              item.name ?? "",
              formatNumber(item.ownedQuantity ?? 0),
              formatNumber(item.readyQuantity ?? 0),
              formatNumber(item.inUseQuantity ?? 0),
              formatNumber(item.damagedQuantity ?? 0),
              formatNumber(item.minimumQuantity ?? 0),
              item.belowMinimum ? (
                <Badge key="flag" tone="wait">
                  Dưới tối thiểu
                </Badge>
              ) : (
                <Badge key="flag" tone="good">
                  Ổn
                </Badge>
              ),
            ])}
          />
        </>
      )}
    </ApiResourceGate>
  );
}
