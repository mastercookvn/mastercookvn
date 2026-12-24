"use client";

import { useCallback, useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { num } from "@/components/ui/tableColumns";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import { getEquipmentReport } from "@/lib/api/reporting";
import { formatMoney, formatNumber } from "@/lib/format";

const COLUMNS = [
  "Sở hữu",
  "Sẵn sàng",
  "Đang dùng",
  "Hư",
  "Tối thiểu",
  "Nhập mua",
  "Hư trong kỳ",
  "Mất",
];

export function EquipmentReportTable() {
  const [belowMinimum, setBelowMinimum] = useState(false);
  const load = useCallback(() => {
    const today = new Date().toISOString().slice(0, 10);
    return fetchAllPages((page) =>
      getEquipmentReport({
        from: `${today.slice(0, 4)}-01-01`,
        to: today,
        belowMinimum: belowMinimum || undefined,
        page,
        size: MAX_PAGE_SIZE,
      })
    );
  }, [belowMinimum]);
  const { state, reload } = useApiResource(load);
  const rows = (state.status === RESOURCE_STATUS.Ready ? state.data : []).map(
    (row) => ({
      name: row.name ?? "",
      counts: [
        row.ownedQuantity,
        row.readyQuantity,
        row.inUseQuantity,
        row.damagedQuantity,
        row.minimumQuantity,
        row.purchased,
        row.damagedDuringPeriod,
        row.lost,
      ].map((value) => value ?? 0),
      compensation: row.compensation ?? 0,
    })
  );

  return (
    <>
      <ApiResourceGate title="Dụng cụ" state={state} onRetry={reload}>
        {() => (
          <DataTable
            label="Báo cáo dụng cụ từ đầu năm"
            searchPlaceholder="Tìm theo tên dụng cụ"
            hint="Số liệu cộng dồn từ đầu năm đến hôm nay."
            filters={
              <CheckboxLabel
                checked={belowMinimum}
                onChange={(event) => setBelowMinimum(event.target.checked)}
              >
                Chỉ loại dưới ngưỡng
              </CheckboxLabel>
            }
            actions={
              <ExportButton
                title="Báo cáo dụng cụ"
                columns={[
                  "Tên dụng cụ",
                  "Số sở hữu",
                  "Số sẵn sàng",
                  "Số đang dùng",
                  "Số đang hư",
                  "Tồn tối thiểu",
                  "Số nhập mua",
                  "Số hư trong kỳ",
                  "Số mất",
                  "Tiền bồi thường (đồng)",
                ]}
                rows={rows.map((row) => [
                  row.name,
                  ...row.counts,
                  row.compensation,
                ])}
              />
            }
            columns={["Dụng cụ", ...COLUMNS.map(num), num("Bồi thường")]}
            rows={rows.map((row) => [
              row.name,
              ...row.counts.map(formatNumber),
              formatMoney(row.compensation),
            ])}
          />
        )}
      </ApiResourceGate>
    </>
  );
}
