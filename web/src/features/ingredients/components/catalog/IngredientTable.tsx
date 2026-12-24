"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer } from "@/components/ui/Drawer";
import { EmptyState } from "@/components/ui/EmptyState";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { RowMenu } from "@/components/ui/RowMenu";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { updateIngredient } from "@/lib/api/catalog";
import { apiErrorMessage } from "@/lib/api/error";
import { formatMoney } from "@/lib/format";

import { useIngredients, type IngredientView } from "../../lib/useInventory";
import { IngredientForm } from "./IngredientForm";

const FORM_ID = "ingredient-form";
const NEW_INGREDIENT = "new";
const TITLE = "Danh mục nguyên liệu";

export function IngredientTable() {
  const { state, reload } = useIngredients();
  return (
    <ApiResourceGate title={TITLE} state={state} onRetry={reload}>
      {(ingredients) => (
        <IngredientCatalog ingredients={ingredients} reload={reload} />
      )}
    </ApiResourceGate>
  );
}

function IngredientCatalog({
  ingredients,
  reload,
}: {
  ingredients: IngredientView[];
  reload: () => void;
}) {
  const showToast = useToast();
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing =
    ingredients.find((ingredient) => ingredient.id === editingId) ?? null;

  /** The API has no delete: an ingredient in recipes or purchases is stopped instead. */
  const setActive = async (ingredient: IngredientView, active: boolean) => {
    try {
      await updateIngredient(ingredient.id ?? "", {
        name: ingredient.name ?? "",
        standardUnit: ingredient.standardUnit ?? "",
        currentPrice: ingredient.currentPrice ?? 0,
        active,
      });
      showToast(
        active
          ? `Đã dùng lại ${ingredient.name}`
          : `Đã ngừng dùng ${ingredient.name}`
      );
      reload();
    } catch (error) {
      showToast(apiErrorMessage(error), "error");
    }
  };

  return (
    <>
      <PanelHeader
        title={TITLE}
        count={ingredients.length}
        actions={
          <>
            <ExportButton
              title="Danh mục nguyên liệu"
              columns={[
                "Tên nguyên liệu",
                "Đơn vị chuẩn",
                "Giá hiện hành (đồng)",
                "Trạng thái",
              ]}
              rows={ingredients.map((row) => [
                row.name ?? "",
                row.standardUnit ?? "",
                row.currentPrice ?? 0,
                row.active ? "Đang dùng" : "Ngừng dùng",
              ])}
            />
            <AddButton onClick={() => setEditingId(NEW_INGREDIENT)}>
              Thêm nguyên liệu
            </AddButton>
          </>
        }
      />
      {ingredients.length === 0 ? (
        <EmptyState>
          Chưa có nguyên liệu. Thêm nguyên liệu để dùng trong định lượng món và
          phiếu nhập.
        </EmptyState>
      ) : (
        <DataTable
          columns={[
            "Nguyên liệu",
            "Đơn vị chuẩn",
            num("Giá hiện hành"),
            "Trạng thái",
            "",
          ]}
          rowActions={ingredients.map((row) => ({
            onSelect: () => setEditingId(row.id ?? null),
            selected: row.id === editingId,
          }))}
          rows={ingredients.map((row) => [
            row.name ?? "",
            row.standardUnit ?? "",
            formatMoney(row.currentPrice ?? 0),
            row.active ? (
              <Badge key="status" tone="good">
                Đang dùng
              </Badge>
            ) : (
              <Badge key="status" tone="error">
                Ngừng dùng
              </Badge>
            ),
            <RowMenu
              key="actions"
              label={`Thao tác với ${row.name}`}
              items={[
                {
                  label: "Sửa tên, đơn vị, giá",
                  onSelect: () => setEditingId(row.id ?? null),
                },
                {
                  label: row.active ? "Ngừng dùng" : "Dùng lại",
                  onSelect: () => void setActive(row, !row.active),
                },
              ]}
            />,
          ])}
        />
      )}
      <Drawer
        open={editingId !== null}
        onOpenChange={(open) => {
          if (!open) setEditingId(null);
        }}
        title={editing ? `Sửa: ${editing.name}` : "Thêm nguyên liệu"}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Thêm nguyên liệu"}
      >
        {editingId === null ? null : (
          <IngredientForm
            key={editingId}
            formId={FORM_ID}
            ingredient={editing}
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
