"use client";

import { useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer } from "@/components/ui/Drawer";
import { EmptyState } from "@/components/ui/EmptyState";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { num } from "@/components/ui/tableColumns";
import { formatNumber } from "@/lib/format";

import {
  useEquipmentStock,
  type EquipmentStockView,
} from "../../lib/useEquipment";
import { DamageHandlingForm } from "./DamageHandlingForm";
import { DamageHistory } from "./DamageHistory";

const FORM_ID = "damage-form";

export function DamagePanel() {
  const { state, reload } = useEquipmentStock();

  return (
    <ApiResourceGate title="Đồ hư cần xử lý" state={state} onRetry={reload}>
      {(stock) => (
        <DamageList
          damaged={stock.filter((item) => (item.damagedQuantity ?? 0) > 0)}
          reload={reload}
        />
      )}
    </ApiResourceGate>
  );
}

function DamageList({
  damaged,
  reload,
}: {
  damaged: EquipmentStockView[];
  reload: () => void;
}) {
  const [handlingId, setHandlingId] = useState<string | null>(null);
  const handling =
    damaged.find((item) => item.equipmentTypeId === handlingId) ?? null;

  return (
    <>
      <PanelHeader title="Đồ hư cần xử lý" count={damaged.length} />
      {damaged.length === 0 ? (
        <EmptyState>Không còn dụng cụ hư cần xử lý.</EmptyState>
      ) : (
        <DataTable
          columns={[
            "Dụng cụ",
            num("Đang hư"),
            num("Sẵn sàng"),
            num("Sở hữu"),
            "",
          ]}
          rows={damaged.map((item) => [
            item.name ?? "",
            `${item.damagedQuantity} ${item.unit}`,
            formatNumber(item.readyQuantity ?? 0),
            formatNumber(item.ownedQuantity ?? 0),
            <Button
              key="handle"
              size="sm"
              onClick={() => setHandlingId(item.equipmentTypeId ?? null)}
            >
              Xử lý
            </Button>,
          ])}
        />
      )}
      <Drawer
        open={handling !== null}
        onOpenChange={(open) => {
          if (!open) setHandlingId(null);
        }}
        title={handling ? `Xử lý đồ hư: ${handling.name}` : "Xử lý đồ hư"}
        formId={FORM_ID}
        submitLabel="Lưu xử lý"
      >
        {handling ? (
          <div className="l-stack">
            <DamageHandlingForm
              key={handling.equipmentTypeId}
              formId={FORM_ID}
              item={handling}
              onSaved={() => {
                setHandlingId(null);
                reload();
              }}
            />
            <DamageHistory item={handling} />
          </div>
        ) : null}
      </Drawer>
    </>
  );
}
