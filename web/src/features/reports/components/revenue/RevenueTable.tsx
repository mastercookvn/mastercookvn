import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatMoney, formatPercent } from "@/lib/format";
import type { MonthlyRevenue } from "../../lib/revenueReport";

export function RevenueTable({ months }: { months: MonthlyRevenue[] }) {
  return (
    <DataTable
      searchable={false}
      columns={[
        "Tháng",
        num("Doanh thu món"),
        num("Food cost"),
        num("Chi phí tiêu thụ"),
        num("Lãi theo nguyên liệu"),
      ]}
      rows={months.map((row) => [
        row.month,
        formatMoney(row.dishRevenue),
        row.foodCost === null ? "Chưa chốt kỳ" : formatPercent(row.foodCost),
        row.consumptionCost === null ? "—" : formatMoney(row.consumptionCost),
        row.margin === null ? "—" : formatMoney(row.margin),
      ])}
    />
  );
}
