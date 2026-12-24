import { FormulaRow } from "@/components/ui/FormulaRow";
import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";
import { formatMoney, formatRate } from "@/lib/format";

import { isKnown, type InventoryPeriodView } from "../../lib/useInventory";

const MISSING = "—";

/** Actual food cost of the whole branch; a period has figures only once closed. */
export function PeriodKpis({ period }: { period: InventoryPeriodView | null }) {
  const closed = period?.status === INVENTORY_PERIOD_STATUS.Closed;
  const money = (value: number | undefined) =>
    closed && isKnown(value) ? formatMoney(value) : MISSING;
  const foodCost = period?.actualFoodCost;
  const profit = period?.ingredientProfit;

  return (
    <FormulaRow
      dividend={{
        label: "Chi phí tiêu thụ",
        value: money(period?.consumptionCost),
        note: "Đầu kỳ + nhập − cuối kỳ",
      }}
      divisor={{
        label: "Doanh thu món",
        value: money(period?.dishRevenue),
        note:
          closed && isKnown(profit)
            ? `Lãi theo nguyên liệu ${formatMoney(profit)}, chưa trừ lương`
            : "Các bữa đã phục vụ trong tháng",
      }}
      result={{
        label: "Food cost thực tế",
        value: closed && isKnown(foodCost) ? formatRate(foodCost) : MISSING,
        note: !closed
          ? "Có sau khi chốt kỳ"
          : isKnown(foodCost)
            ? "Toàn cơ sở"
            : "Chưa xác định",
      }}
    />
  );
}
