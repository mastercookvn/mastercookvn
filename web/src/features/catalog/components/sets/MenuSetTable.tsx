"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer } from "@/components/ui/Drawer";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { RowMenu } from "@/components/ui/RowMenu";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { formatMoney } from "@/lib/format";
import { type MenuSet } from "@/models/catalog";
import { useDemoState } from "@/lib/demoStore";
import { saveMenuSet } from "@/lib/remote/catalog";

import { MenuSetForm } from "./MenuSetForm";

const FORM_ID = "menu-set-form";
const NEW_SET = "new";

export function MenuSetTable() {
  const showToast = useToast();
  const menuSets = useDemoState((state) => state.menuSets);
  const dishes = useDemoState((state) => state.dishes);
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing = menuSets.find((set) => set.id === editingId) ?? null;

  const dishesOf = (dishIds: string[]) =>
    dishes.filter((dish) => dishIds.includes(dish.id));

  const toggleActive = async (set: MenuSet) => {
    const outcome = await saveMenuSet(set.id, {
      name: set.name,
      description: set.description,
      dishIds: set.dishIds,
      available: set.active === false,
    });
    showToast(
      !outcome.ok
        ? outcome.errors[0]
        : set.active === false
          ? `Đã mở lại ${set.name}`
          : `Đã ngưng ${set.name}`,
      outcome.ok ? "success" : "error"
    );
  };

  return (
    <>
      <PanelHeader
        title="Set thực đơn"
        count={menuSets.length}
        actions={
          <AddButton onClick={() => setEditingId(NEW_SET)}>
            Thêm set thực đơn
          </AddButton>
        }
      />
      <DataTable
        columns={[
          "Set",
          "Số món",
          "Danh sách món",
          num("Giá / bàn chuẩn"),
          "Trạng thái",
          "",
        ]}
        rowActions={menuSets.map((set) => ({
          onSelect: () => setEditingId(set.id),
          selected: set.id === editingId,
        }))}
        rows={menuSets.map((set) => [
          <b key="name">{set.name}</b>,
          set.dishIds.length,
          <span key="dishes" className="text-small text-soft">
            {dishesOf(set.dishIds)
              .map((dish) => dish.name)
              .join(", ")}
          </span>,
          formatMoney(
            dishesOf(set.dishIds).reduce((sum, dish) => sum + dish.price, 0)
          ),
          set.active === false ? (
            <Badge key="status" tone="neutral">
              Ngưng
            </Badge>
          ) : (
            <Badge key="status" tone="good">
              Đang phục vụ
            </Badge>
          ),
          <RowMenu
            key="actions"
            label={`Thao tác với ${set.name}`}
            items={[
              { label: "Sửa set", onSelect: () => setEditingId(set.id) },
              {
                label: set.active === false ? "Phục vụ lại" : "Ngưng phục vụ",
                onSelect: () => toggleActive(set),
              },
            ]}
          />,
        ])}
      />
      <Drawer
        open={editingId !== null}
        onOpenChange={(open) => {
          if (!open) setEditingId(null);
        }}
        title={editing ? `Sửa set: ${editing.name}` : "Thêm set thực đơn"}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Thêm set"}
      >
        {editingId === null ? null : (
          <MenuSetForm
            key={editingId}
            formId={FORM_ID}
            set={editing}
            onSaved={() => setEditingId(null)}
          />
        )}
      </Drawer>
    </>
  );
}
