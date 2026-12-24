"use client";

import { Suspense, useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Drawer, DRAWER_SIZE } from "@/components/ui/Drawer";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { Skeleton } from "@/components/ui/Skeleton";
import { formatDayMonthYear } from "@/lib/format";

import { formatMonth } from "../../lib/inventoryMonth";
import {
  useIngredientPurchases,
  type IngredientPurchaseView,
  type IngredientView,
} from "../../lib/useInventory";
import { MonthSwitcher, useInventoryMonth } from "../period/MonthSwitcher";
import { PurchaseForm } from "./PurchaseForm";
import { SavedPurchasesTable } from "./SavedPurchasesTable";

const FORM_ID = "ingredient-purchase-form";
const TITLE = "Phiếu nhập nguyên liệu";
const NEW_PURCHASE = "new";

export function PurchasesPanel() {
  return (
    <Suspense fallback={<Skeleton className="h-96" />}>
      <MonthPurchases />
    </Suspense>
  );
}

function MonthPurchases() {
  const [month, setMonth] = useInventoryMonth();
  if (!month) return <Skeleton className="h-96" />;
  return <PurchasesOfMonth month={month} onMonthChange={setMonth} />;
}

function PurchasesOfMonth({
  month,
  onMonthChange,
}: {
  month: string;
  onMonthChange: (month: string) => void;
}) {
  const { state, reload } = useIngredientPurchases(month);

  return (
    <ApiResourceGate title={TITLE} state={state} onRetry={reload}>
      {({ purchases, ingredients }) => (
        <PurchasesView
          month={month}
          onMonthChange={onMonthChange}
          purchases={purchases}
          ingredients={ingredients}
          reload={reload}
        />
      )}
    </ApiResourceGate>
  );
}

function PurchasesView({
  month,
  onMonthChange,
  purchases,
  ingredients,
  reload,
}: {
  month: string;
  onMonthChange: (month: string) => void;
  purchases: IngredientPurchaseView[];
  ingredients: IngredientView[];
  reload: () => void;
}) {
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing =
    purchases.find((purchase) => purchase.id === editingId) ?? null;

  return (
    <>
      <PanelHeader
        title={TITLE}
        subtitle="Phiếu nhập không gắn với bữa tiệc. Tháng đã chốt không ghi hoặc sửa phiếu được."
        count={purchases.length}
        actions={
          <>
            <MonthSwitcher month={month} onChange={onMonthChange} />
            <ExportButton
              title={`Phiếu nhập nguyên liệu tháng ${formatMonth(month)}`}
              columns={[
                "Mã phiếu",
                "Ngày nhập",
                "Nhà cung cấp",
                "Số điện thoại",
                "Nguyên liệu",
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
                  line.ingredientName ?? "",
                  line.quantity ?? 0,
                  line.unitSnapshot ?? "",
                  line.unitPrice ?? 0,
                  line.amount ?? 0,
                ])
              )}
            />
            <AddButton
              disabled={ingredients.length === 0}
              onClick={() => setEditingId(NEW_PURCHASE)}
            >
              Tạo phiếu nhập
            </AddButton>
          </>
        }
      />
      <SavedPurchasesTable
        purchases={purchases}
        emptyText={
          ingredients.length === 0
            ? "Danh mục chưa có nguyên liệu đang dùng. Quản lý cơ sở thêm nguyên liệu trước khi ghi phiếu nhập."
            : `Tháng ${formatMonth(month)} chưa có phiếu nhập. Bấm “Tạo phiếu nhập” để ghi phiếu.`
        }
        selectedId={editingId}
        onSelect={setEditingId}
      />
      <Drawer
        open={editingId !== null}
        onOpenChange={(open) => {
          if (!open) setEditingId(null);
        }}
        title={
          editing
            ? `Sửa phiếu ${editing.code ?? ""}`
            : "Tạo phiếu nhập nguyên liệu"
        }
        size={DRAWER_SIZE.Large}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Lưu phiếu nhập"}
      >
        {editingId === null ? null : (
          <PurchaseForm
            key={editingId}
            formId={FORM_ID}
            purchase={editing}
            ingredients={ingredients}
            onSaved={() => {
              setEditingId(null);
              reload();
            }}
          />
        )}
      </Drawer>
    </>
  );
}
