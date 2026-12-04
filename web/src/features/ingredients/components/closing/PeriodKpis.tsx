"use client";

import { StatTile } from "@/components/ui/StatTile";

import { formatMoney, formatPercent } from "@/lib/format";

import type { InventoryPeriod } from "../../lib/inventoryPeriod";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export function PeriodKpis({ period }: { period: InventoryPeriod }) {
  const settings = useBusinessSettings();
  return (
    <div className="l-grid l-grid-4">
      <StatTile value={formatMoney(period.cost)} label="Chi phí tiêu thụ" />
      <StatTile value={formatMoney(period.dishRevenue)} label="Doanh thu món" />
      <StatTile
        value={
          period.foodCost === null
            ? "Chưa xác định"
            : formatPercent(period.foodCost)
        }
        label={`Food cost thực tế toàn cơ sở, mục tiêu ${formatPercent(settings.targetFoodCost, 0)}`}
      />
      <StatTile
        value={formatMoney(period.margin)}
        label="Lãi theo nguyên liệu, chưa trừ lương"
      />
    </div>
  );
}
