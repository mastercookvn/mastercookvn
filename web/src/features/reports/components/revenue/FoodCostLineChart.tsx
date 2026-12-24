"use client";

import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { formatPercent, formatRate } from "@/lib/format";
import { shortMonth, type MonthlyRevenue } from "../../lib/revenueReport";

const WIDTH = 460;
const HEIGHT = 180;
const x = (index: number, count: number) =>
  36 + (index * (WIDTH - 60)) / Math.max(count - 1, 1);
const LINE = "var(--color-wait)";
const AXIS = "var(--color-ink-subtle)";

export function FoodCostLineChart({
  months: allMonths,
}: {
  months: MonthlyRevenue[];
}) {
  // Months whose inventory is not closed have no food cost yet.
  const months = allMonths.flatMap((row) =>
    row.foodCost === null ? [] : [{ month: row.month, foodCost: row.foodCost }]
  );
  const target = useBusinessSettings().targetFoodCost;
  const values = [target, ...months.map((row) => row.foodCost)];
  const minimum = Math.min(0.3, ...values);
  const maximum = Math.max(0.4, ...values);
  const padding = (maximum - minimum) * 0.1;
  const y = (value: number) =>
    HEIGHT -
    32 -
    ((value - minimum + padding) / (maximum - minimum + padding * 2)) *
      (HEIGHT - 56);
  const points = months
    .map(
      (row, index) => `${x(index, months.length)},${y(row.foodCost).toFixed(1)}`
    )
    .join(" ");

  return (
    <Card>
      <CardTitle>
        Food cost thực tế theo tháng (nét đứt: mục tiêu {formatRate(target)})
      </CardTitle>
      <svg
        viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
        className="block h-auto w-full"
        role="img"
        aria-label="Food cost các tháng"
      >
        <line
          x1="36"
          x2={WIDTH - 24}
          y1={y(target)}
          y2={y(target)}
          stroke={AXIS}
          strokeDasharray="4 4"
        />
        <polyline points={points} fill="none" stroke={LINE} strokeWidth="2" />
        {months.map((row, index) => (
          <g key={row.month}>
            <title>{`${row.month}: ${formatPercent(row.foodCost)}`}</title>
            <circle
              cx={x(index, months.length)}
              cy={y(row.foodCost).toFixed(1)}
              r="4.5"
              fill={LINE}
              stroke="#fff"
              strokeWidth="2"
            />
            <text
              x={x(index, months.length)}
              y={(y(row.foodCost) - 10).toFixed(1)}
              textAnchor="middle"
              fontSize="11"
              fill="var(--color-ink)"
            >
              {formatRate(row.foodCost)}
            </text>
            <text
              x={x(index, months.length)}
              y={HEIGHT - 6}
              textAnchor="middle"
              fontSize="11"
              fill={AXIS}
            >
              {shortMonth(row.month)}
            </text>
          </g>
        ))}
      </svg>
    </Card>
  );
}
