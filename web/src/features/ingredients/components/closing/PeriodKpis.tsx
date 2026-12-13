import { StatTile } from "@/components/ui/StatTile";
import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";
import { formatMoney, formatPercent } from "@/lib/format";

import { isKnown, type InventoryPeriodView } from "../../lib/useInventory";

const NOT_CLOSED = "Chưa chốt";

export function PeriodKpis({ period }: { period: InventoryPeriodView | null }) {
  const closed = period?.status === INVENTORY_PERIOD_STATUS.Closed;
  const foodCost = period?.actualFoodCost;
  const money = (value: number | undefined) =>
    closed && isKnown(value) ? formatMoney(value) : NOT_CLOSED;

  return (
    <div className="l-grid l-grid-4">
      <StatTile
        value={money(period?.consumptionCost)}
        label="Chi phí tiêu thụ"
      />
      <StatTile value={money(period?.dishRevenue)} label="Doanh thu món" />
      <StatTile
        value={
          !closed
            ? NOT_CLOSED
            : isKnown(foodCost)
              ? formatPercent(foodCost)
              : "Chưa xác định"
        }
        label="Food cost thực tế toàn cơ sở"
      />
      <StatTile
        value={money(period?.ingredientProfit)}
        label="Lãi theo nguyên liệu, chưa trừ lương"
      />
    </div>
  );
}
