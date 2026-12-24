import { StatTile } from "@/components/ui/StatTile";
import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";
import { formatMoney, formatPercent } from "@/lib/format";

import { isKnown, type InventoryPeriodView } from "../../lib/useInventory";

const NOT_CLOSED = "Chưa chốt";
const UNKNOWN = "Chưa xác định";

export function PeriodKpis({
  period,
  announceUnclosed,
}: {
  period: InventoryPeriodView | null;
  /** Off when a banner above already says the period is not closed. */
  announceUnclosed: boolean;
}) {
  const closed = period?.status === INVENTORY_PERIOD_STATUS.Closed;
  const foodCost = period?.actualFoodCost;
  const money = (value: number | undefined) =>
    closed && isKnown(value) ? formatMoney(value) : undefined;

  const tiles = [
    { label: "Chi phí tiêu thụ", value: money(period?.consumptionCost) },
    { label: "Doanh thu món", value: money(period?.dishRevenue) },
    {
      label: "Food cost thực tế toàn cơ sở",
      value: closed && isKnown(foodCost) ? formatPercent(foodCost) : undefined,
      missing: UNKNOWN,
    },
    {
      label: "Lãi theo nguyên liệu, chưa trừ lương",
      value: money(period?.ingredientProfit),
    },
  ];

  return (
    <>
      {!closed && announceUnclosed ? (
        <p className="text-small text-soft">Số liệu kỳ này chưa chốt</p>
      ) : null}
      <div className="stat-row">
        {tiles.map(({ label, value, missing = NOT_CLOSED }) => (
          <StatTile
            key={label}
            label={label}
            value={value}
            // While the whole period is open, one line above speaks for all.
            hint={closed && !value ? missing : undefined}
          />
        ))}
      </div>
    </>
  );
}
