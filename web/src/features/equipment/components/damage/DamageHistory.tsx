"use client";

import { useCallback } from "react";

import { ApiErrorState } from "@/components/ui/ApiErrorState";
import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { Skeleton } from "@/components/ui/Skeleton";
import { num } from "@/components/ui/tableColumns";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";
import { listEquipmentDamageHandlings } from "@/lib/api/equipment";
import { formatDayMonthYear, formatNumber } from "@/lib/format";

import {
  DAMAGE_ACTION_LABEL,
  type EquipmentStockView,
} from "../../lib/useEquipment";

const RECENT_HANDLINGS = 5;

/** UC-KHO-08: the latest handlings of one equipment type, newest first. */
export function DamageHistory({ item }: { item: EquipmentStockView }) {
  const equipmentTypeId = item.equipmentTypeId ?? "";
  const load = useCallback(
    () =>
      listEquipmentDamageHandlings(equipmentTypeId, {
        size: RECENT_HANDLINGS,
      }).then((page) => page.items ?? []),
    [equipmentTypeId]
  );
  const { state, reload } = useApiResource(load);

  return (
    <section className="l-stack">
      <h3 className="card-title card-title-flush">Lịch sử xử lý gần đây</h3>
      {state.status === RESOURCE_STATUS.Loading ? (
        <Skeleton className="h-24" />
      ) : state.status === RESOURCE_STATUS.Failed ? (
        <ApiErrorState error={state.error} onRetry={reload} />
      ) : state.data.length === 0 ? (
        <EmptyState>Chưa xử lý lần nào.</EmptyState>
      ) : (
        <DataTable
          columns={["Ngày", "Cách xử lý", num("Số lượng"), "Lý do"]}
          rows={state.data.map((handling) => [
            formatDayMonthYear(new Date(handling.occurredAt ?? "")),
            handling.action ? DAMAGE_ACTION_LABEL[handling.action] : "",
            `${formatNumber(handling.quantity ?? 0)} ${item.unit}`,
            handling.reason ?? "",
          ])}
        />
      )}
    </section>
  );
}
