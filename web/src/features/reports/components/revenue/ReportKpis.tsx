import { StatTile } from "@/components/ui/StatTile";
import { formatMoney, formatPercent } from "@/lib/format";

import type { RevenueReport } from "../../lib/revenueReport";

const NOT_CLOSED = "Chưa chốt";

export function ReportKpis({ report }: { report: RevenueReport }) {
  return (
    <div className="stat-row">
      <StatTile value={formatMoney(report.dishRevenue)} label="Doanh thu món" />
      <StatTile
        value={
          report.foodCost === null ? undefined : formatPercent(report.foodCost)
        }
        hint={report.foodCost === null ? NOT_CLOSED : undefined}
        label="Food cost thực tế"
      />
      <StatTile
        value={report.margin === null ? undefined : formatMoney(report.margin)}
        hint={report.margin === null ? NOT_CLOSED : undefined}
        label="Lãi theo nguyên liệu"
      />
      <StatTile
        value={
          report.averageRating === null
            ? undefined
            : `${report.averageRating.toLocaleString("vi-VN")} / 5`
        }
        label="Điểm đánh giá trung bình"
      />
    </div>
  );
}
