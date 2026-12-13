"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer } from "@/components/ui/Drawer";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { RowMenu } from "@/components/ui/RowMenu";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { EQUIPMENT_BASIS, EQUIPMENT_BASIS_LABEL } from "@/constants/equipment";
import { ROLE, type Role } from "@/constants/roles";
import { updateEquipmentType } from "@/lib/api/equipment";
import { apiErrorMessage } from "@/lib/api/error";
import { formatMoney, formatNumber, formatPercent } from "@/lib/format";

import {
  useEquipmentTypes,
  type EquipmentTypeView,
} from "../../lib/useEquipment";
import { EquipmentForm } from "./EquipmentForm";

const FORM_ID = "equipment-form";
const NEW_EQUIPMENT = "new";

export function EquipmentCatalogTable({ roles }: { roles: Role[] }) {
  const { state, reload } = useEquipmentTypes();

  return (
    <ApiResourceGate title="Danh mục dụng cụ" state={state} onRetry={reload}>
      {(types) => (
        <EquipmentCatalog
          types={types}
          canEdit={roles.includes(ROLE.BranchManager)}
          reload={reload}
        />
      )}
    </ApiResourceGate>
  );
}

function EquipmentCatalog({
  types,
  canEdit,
  reload,
}: {
  types: EquipmentTypeView[];
  canEdit: boolean;
  reload: () => void;
}) {
  const showToast = useToast();
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing = types.find((item) => item.id === editingId) ?? null;

  const setActive = async (item: EquipmentTypeView, active: boolean) => {
    try {
      await updateEquipmentType(item.id ?? "", {
        name: item.name ?? "",
        unit: item.unit ?? "",
        basis: item.basis ?? EQUIPMENT_BASIS.Manual,
        rate: item.rate,
        reserveRate: item.reserveRate,
        minimumQuantity: item.minimumQuantity ?? 0,
        compensationUnitPrice: item.compensationUnitPrice ?? 0,
        active,
      });
      showToast(
        active ? `Đã dùng lại ${item.name}` : `Đã ngừng sử dụng ${item.name}`
      );
      reload();
    } catch (error) {
      showToast(apiErrorMessage(error), "error");
    }
  };

  return (
    <>
      <PanelHeader
        title="Danh mục dụng cụ"
        count={types.length}
        actions={
          canEdit ? (
            <AddButton onClick={() => setEditingId(NEW_EQUIPMENT)}>
              Thêm dụng cụ
            </AddButton>
          ) : null
        }
      />
      <DataTable
        columns={[
          "Dụng cụ",
          "Đơn vị",
          "Cơ sở định mức",
          num("Định mức"),
          num("Dự trù"),
          num("Tối thiểu"),
          num("Giá bồi thường"),
          "Trạng thái",
          ...(canEdit ? [""] : []),
        ]}
        rows={types.map((item) => [
          item.name ?? "",
          item.unit ?? "",
          item.basis ? EQUIPMENT_BASIS_LABEL[item.basis] : "",
          item.rate ?? "Nhập tay",
          item.basis === EQUIPMENT_BASIS.Manual
            ? "Trống"
            : item.reserveRate === undefined
              ? "Mặc định"
              : formatPercent(item.reserveRate, 0),
          formatNumber(item.minimumQuantity ?? 0),
          formatMoney(item.compensationUnitPrice ?? 0),
          item.active ? (
            <Badge key="status" tone="good">
              Đang dùng
            </Badge>
          ) : (
            <Badge key="status" tone="error">
              Ngừng dùng
            </Badge>
          ),
          ...(canEdit
            ? [
                <RowMenu
                  key="actions"
                  label={`Thao tác với ${item.name}`}
                  items={[
                    {
                      label: "Sửa dụng cụ",
                      onSelect: () => setEditingId(item.id ?? null),
                    },
                    {
                      label: item.active ? "Ngừng sử dụng" : "Dùng lại",
                      onSelect: () => void setActive(item, !item.active),
                    },
                  ]}
                />,
              ]
            : []),
        ])}
      />
      <Drawer
        open={editingId !== null}
        onOpenChange={(open) => {
          if (!open) setEditingId(null);
        }}
        title={editing ? `Sửa: ${editing.name}` : "Thêm dụng cụ"}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Thêm dụng cụ"}
      >
        {editingId === null ? null : (
          <EquipmentForm
            key={editingId}
            formId={FORM_ID}
            item={editing}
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
