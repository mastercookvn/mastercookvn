"use client";

import { useCallback, useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { EmptyState } from "@/components/ui/EmptyState";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";

import {
  loadRevenueReport,
  type ReportRange,
  type RevenueReport,
} from "../../lib/revenueReport";
import { CashFlowCard } from "./CashFlowCard";
import { FoodCostLineChart } from "./FoodCostLineChart";
import { OrderStatsCard } from "./OrderStatsCard";
import { ReportFilters } from "./ReportFilters";
import { ReportKpis } from "./ReportKpis";
import { RevenueBarChart } from "./RevenueBarChart";
import { RevenueTable } from "./RevenueTable";

const thisYear = (): ReportRange => {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  return {
    fromMonth: `${now.getFullYear()}-01`,
    toMonth: `${now.getFullYear()}-${month}`,
  };
};

export function RevenuePanel() {
  const [range, setRange] = useState(thisYear);
  const load = useCallback(() => loadRevenueReport(range), [range]);
  const { state, reload } = useApiResource(load);
  const report: RevenueReport | null =
    state.status === RESOURCE_STATUS.Ready ? state.data : null;

  return (
    <>
      <PanelHeader
        title="Doanh thu và food cost"
        actions={
          report ? (
            <ExportButton
              title="Báo cáo doanh thu và chi phí nguyên liệu"
              columns={[
                "Tháng",
                "Doanh thu món (đồng)",
                "Tỷ lệ chi phí nguyên liệu (%)",
                "Chi phí nguyên liệu tiêu thụ (đồng)",
                "Lãi sau chi phí nguyên liệu (đồng)",
              ]}
              rows={report.months.map((row) => [
                row.month,
                row.dishRevenue,
                row.foodCost === null
                  ? ""
                  : Math.round(row.foodCost * 1000) / 10,
                row.consumptionCost ?? "",
                row.margin ?? "",
              ])}
            />
          ) : null
        }
      />
      <ReportFilters range={range} onChange={setRange} />
      <ApiResourceGate title="Số liệu trong kỳ" state={state} onRetry={reload}>
        {(data) =>
          data.months.length ? (
            <>
              <ReportKpis report={data} />
              <div className="l-grid l-grid-2">
                <RevenueBarChart months={data.months} />
                <FoodCostLineChart months={data.months} />
              </div>
              <RevenueTable months={data.months} />
              <div className="l-grid l-grid-2">
                <CashFlowCard period={data.period} cashFlow={data.cashFlow} />
                <OrderStatsCard
                  period={data.period}
                  orderStats={data.orderStats}
                />
              </div>
            </>
          ) : (
            <EmptyState>Chưa có doanh thu trong kỳ này.</EmptyState>
          )
        }
      </ApiResourceGate>
    </>
  );
}
