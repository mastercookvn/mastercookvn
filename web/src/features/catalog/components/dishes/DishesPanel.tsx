"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Button } from "@/components/ui/Button";
import { Drawer, DRAWER_SIZE } from "@/components/ui/Drawer";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { useToast } from "@/components/ui/Toast";
import { RowMenu } from "@/components/ui/RowMenu";
import { useCategoryName } from "@/lib/catalog";
import { type CatalogDish } from "@/models/catalog";
import { useDemoState } from "@/lib/demoStore";
import { saveDish } from "@/lib/remote/catalog";

import { DishForm, NEW_DISH_ID } from "./DishForm";
import { DishTable } from "./DishTable";

const FORM_ID = "dish-form";

export function DishesPanel() {
  const showToast = useToast();
  const dishes = useDemoState((state) => state.dishes);
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing = dishes.find((dish) => dish.id === editingId) ?? null;

  const categoryName = useCategoryName();

  const toggleActive = async (dish: CatalogDish) => {
    const outcome = await saveDish(
      dish.id,
      {
        categoryId: dish.category,
        name: dish.name,
        description: dish.description,
        standardPrice: dish.price,
        imageId: dish.imageId,
        externalImageUrl: dish.externalImageUrl,
        available: !dish.active,
      },
      null,
      null
    );
    showToast(
      !outcome.ok
        ? outcome.errors[0]
        : dish.active
          ? "Đã ngưng phục vụ. Hợp đồng đã chốt không đổi."
          : "Đã phục vụ lại món này.",
      outcome.ok ? "success" : "error"
    );
  };

  return (
    <>
      <PanelHeader
        title="Món và định lượng"
        count={dishes.length}
        actions={
          <>
            <ExportButton
              fileName="danh-sach-mon"
              columns={[
                "Mã",
                "Món",
                "Loại",
                "Giá bán (đ)",
                "Trạng thái",
                "Mô tả",
              ]}
              rows={dishes.map((dish) => [
                dish.id,
                dish.name,
                categoryName(dish.category),
                dish.price,
                dish.active ? "Đang phục vụ" : "Ngưng",
                dish.description,
              ])}
            />
            <AddButton onClick={() => setEditingId(NEW_DISH_ID)}>
              Thêm món
            </AddButton>
          </>
        }
      />
      <DishTable
        dishes={dishes}
        selectedId={editingId ?? ""}
        onSelect={setEditingId}
        renderActions={(dish) => (
          <RowMenu
            key="actions"
            label={`Thao tác với ${dish.name}`}
            items={[
              { label: "Sửa món", onSelect: () => setEditingId(dish.id) },
              {
                label: dish.active ? "Ngưng phục vụ" : "Phục vụ lại",
                onSelect: () => toggleActive(dish),
              },
            ]}
          />
        )}
      />
      <Drawer
        open={editingId !== null}
        onOpenChange={(open) => {
          if (!open) setEditingId(null);
        }}
        title={editing ? `Sửa món: ${editing.name}` : "Thêm món"}
        size={DRAWER_SIZE.Large}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Thêm món"}
        footerStart={
          editing ? (
            <Button
              variant={editing.active ? "danger" : "default"}
              onClick={() => toggleActive(editing)}
            >
              {editing.active ? "Ngưng phục vụ" : "Phục vụ lại"}
            </Button>
          ) : null
        }
      >
        <DishForm
          key={editingId}
          formId={FORM_ID}
          dish={editing}
          onSaved={() => setEditingId(null)}
        />
      </Drawer>
    </>
  );
}
