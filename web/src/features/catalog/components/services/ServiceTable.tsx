"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Badge } from "@/components/ui/Badge";
import { RowMenu } from "@/components/ui/RowMenu";
import { useToast } from "@/components/ui/Toast";
import { type Service } from "@/models/catalog";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { Drawer } from "@/components/ui/Drawer";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { formatMoney } from "@/lib/format";
import { useDemoState } from "@/lib/demoStore";
import { saveService } from "@/lib/remote/catalog";

import { ServiceForm } from "./ServiceForm";

const FORM_ID = "service-form";
const NEW_SERVICE_ID = "new";

export function ServiceTable() {
  const services = useDemoState((state) => state.services);
  const [editingId, setEditingId] = useState<string | null>(null);
  const editing = services.find((service) => service.id === editingId) ?? null;
  const showToast = useToast();

  const toggleActive = async (service: Service) => {
    const outcome = await saveService(service.id, {
      name: service.name,
      description: service.description,
      unit: service.unit,
      unitPrice: service.price,
      active: service.active === false,
    });
    showToast(
      !outcome.ok
        ? outcome.errors[0]
        : service.active === false
          ? `Đã cung cấp lại ${service.name}`
          : `Đã ngưng ${service.name}`,
      outcome.ok ? "success" : "error"
    );
  };

  return (
    <>
      <PanelHeader
        title="Dịch vụ"
        count={services.length}
        actions={
          <AddButton onClick={() => setEditingId(NEW_SERVICE_ID)}>
            Thêm dịch vụ
          </AddButton>
        }
      />
      <DataTable
        alwaysShowSearch
        searchPlaceholder="Tìm theo tên, mô tả, đơn vị"
        columns={[
          "Dịch vụ",
          "Mô tả",
          "Đơn vị",
          num("Đơn giá"),
          "Trạng thái",
          "",
        ]}
        rowActions={services.map((service) => ({
          onSelect: () => setEditingId(service.id),
          selected: service.id === editingId,
        }))}
        rows={services.map((service) => [
          service.name,
          <span key="description" className="text-small text-soft">
            {service.description}
          </span>,
          service.unit,
          formatMoney(service.price),
          service.active === false ? (
            <Badge key="status" tone="neutral">
              Ngưng
            </Badge>
          ) : (
            <Badge key="status" tone="good">
              Đang cung cấp
            </Badge>
          ),
          <RowMenu
            key="actions"
            label={`Thao tác với ${service.name}`}
            items={[
              {
                label: "Sửa dịch vụ",
                onSelect: () => setEditingId(service.id),
              },
              {
                label:
                  service.active === false ? "Cung cấp lại" : "Ngưng cung cấp",
                onSelect: () => toggleActive(service),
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
        title={editing ? `Sửa dịch vụ: ${editing.name}` : "Thêm dịch vụ"}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu thay đổi" : "Thêm dịch vụ"}
      >
        <ServiceForm
          key={editingId}
          formId={FORM_ID}
          service={editing}
          onSaved={() => setEditingId(null)}
        />
      </Drawer>
    </>
  );
}
