"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Alert } from "@/components/ui/Alert";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { Drawer, DRAWER_SIZE } from "@/components/ui/Drawer";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { formatDayMonthYear } from "@/lib/format";

import {
  lastPurchasePrices,
  shortfall,
  useEquipmentPurchases,
  type EquipmentPurchaseView,
  type EquipmentStockView,
} from "../../lib/useEquipment";
import { EquipmentPurchaseForm } from "./EquipmentPurchaseForm";
import { SavedEquipmentPurchases } from "./SavedEquipmentPurchases";

const FORM_ID = "equipment-purchase-form";

const DRAFT = {
  Closed: "closed",
  Blank: "blank",
  Shortfall: "shortfall",
} as const;

type Draft = (typeof DRAFT)[keyof typeof DRAFT];

export function EquipmentPurchasesPanel() {
  const { state, reload } = useEquipmentPurchases();

  return (
    <ApiResourceGate
      title="Phiếu nhập mua dụng cụ"
      state={state}
      onRetry={reload}
    >
      {({ stock, purchases }) => (
        <PurchasesView stock={stock} purchases={purchases} reload={reload} />
      )}
    </ApiResourceGate>
  );
}

function PurchasesView({
  stock,
  purchases,
  reload,
}: {
  stock: EquipmentStockView[];
  purchases: EquipmentPurchaseView[];
  reload: () => void;
}) {
  const [draft, setDraft] = useState<Draft>(DRAFT.Closed);
  const belowMinimum = stock.filter((item) => shortfall(item) > 0);

  return (
    <>
      <PanelHeader
        title="Phiếu nhập mua dụng cụ"
        count={purchases.length}
        actions={
          <>
            <ExportButton
              title="Phiếu nhập mua dụng cụ"
              columns={[
                "Mã phiếu",
                "Ngày nhập",
                "Nhà cung cấp",
                "Số điện thoại",
                "Tên dụng cụ",
                "Số lượng",
                "Đơn vị",
                "Đơn giá (đồng)",
                "Thành tiền (đồng)",
              ]}
              rows={purchases.flatMap((purchase) =>
                (purchase.lines ?? []).map((line) => [
                  purchase.code ?? "",
                  formatDayMonthYear(new Date(purchase.enteredAt ?? "")),
                  purchase.supplierName ?? "",
                  purchase.supplierPhone ?? "",
                  line.nameSnapshot ?? "",
                  line.quantity ?? 0,
                  line.unitSnapshot ?? "",
                  line.unitPrice ?? 0,
                  line.amount ?? 0,
                ])
              )}
            />
            <AddButton
              disabled={stock.length === 0}
              onClick={() => setDraft(DRAFT.Blank)}
            >
              Tạo phiếu nhập
            </AddButton>
          </>
        }
      />

      {belowMinimum.length > 0 ? (
        <Alert tone="wait" className="l-between">
          <span>
            {belowMinimum.length} loại đang dưới tồn tối thiểu:{" "}
            {belowMinimum
              .map((item) => `${item.name} (thiếu ${shortfall(item)})`)
              .join(", ")}
            .
          </span>
          <Button size="sm" onClick={() => setDraft(DRAFT.Shortfall)}>
            Tạo phiếu cho hàng thiếu
          </Button>
        </Alert>
      ) : null}

      <SavedEquipmentPurchases purchases={purchases} />

      <Drawer
        open={draft !== DRAFT.Closed}
        onOpenChange={(open) => {
          if (!open) setDraft(DRAFT.Closed);
        }}
        title="Tạo phiếu nhập mua dụng cụ"
        size={DRAWER_SIZE.Large}
        formId={FORM_ID}
        submitLabel="Lưu phiếu nhập"
      >
        {draft === DRAFT.Closed ? null : (
          <EquipmentPurchaseForm
            formId={FORM_ID}
            stock={stock}
            lastPrices={lastPurchasePrices(purchases)}
            fillShortfall={draft === DRAFT.Shortfall}
            onSaved={() => {
              setDraft(DRAFT.Closed);
              reload();
            }}
          />
        )}
      </Drawer>
    </>
  );
}
