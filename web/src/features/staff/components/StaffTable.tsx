"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Badge } from "@/components/ui/Badge";
import { RowMenu } from "@/components/ui/RowMenu";
import { useToast } from "@/components/ui/Toast";
import { type Staff } from "@/models/people";
import { STAFF_POSITION_LABEL, STAFF_TYPE_LABEL } from "@/constants/staffing";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer, DRAWER_SIZE } from "@/components/ui/Drawer";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { useDemoState } from "@/lib/demoStore";
import { saveStaffMember } from "@/lib/remote/catalog";

import { StaffForm } from "./StaffForm";

const FORM_ID = "staff-form";
const NEW_STAFF = "new";

const initials = (name: string) =>
  name
    .split(" ")
    .slice(-2)
    .map((word) => word[0])
    .join("");

export function StaffTable() {
  const showToast = useToast();
  const staff = useDemoState((state) => state.staff);
  const setActive = async (member: Staff, active: boolean) => {
    const outcome = await saveStaffMember(member.id, {
      name: member.name,
      phone: member.phone,
      type: member.type,
      position: member.position,
      active,
    });
    showToast(
      !outcome.ok
        ? outcome.errors[0]
        : active
          ? `${member.name} đi làm lại, chọn được khi phân công`
          : `${member.name} ngưng làm, không nhận việc mới`,
      outcome.ok ? "success" : "error"
    );
  };
  const [editingPhone, setEditingPhone] = useState<string | null>(null);
  const editing = staff.find((member) => member.phone === editingPhone) ?? null;

  return (
    <>
      <PanelHeader
        title="Hồ sơ nhân sự"
        count={staff.length}
        actions={
          <AddButton onClick={() => setEditingPhone(NEW_STAFF)}>
            Thêm nhân viên
          </AddButton>
        }
      />
      <DataTable
        searchPlaceholder="Tìm theo tên, SĐT, vị trí"
        columns={["Nhân viên", "Vị trí", "Loại", "Trạng thái", ""]}
        rowActions={staff.map((member) => ({
          onSelect: () => setEditingPhone(member.phone),
          selected: member.phone === editingPhone,
        }))}
        rows={staff.map((member) => [
          <span key="name" className="person-cell">
            <span className="avatar">{initials(member.name)}</span>
            <span className="l-stack gap-0">
              <b>{member.name}</b>
              <small className="text-soft">{member.phone}</small>
            </span>
          </span>,
          STAFF_POSITION_LABEL[member.position],
          STAFF_TYPE_LABEL[member.type],
          member.active ? (
            <Badge key="status" tone="good">
              Đang làm
            </Badge>
          ) : (
            <Badge key="status" tone="neutral">
              Ngưng làm
            </Badge>
          ),
          <RowMenu
            key="actions"
            label={`Thao tác với ${member.name}`}
            items={[
              {
                label: "Xem, sửa hồ sơ",
                onSelect: () => setEditingPhone(member.phone),
              },
              {
                label: member.active ? "Ngưng làm" : "Đi làm lại",
                onSelect: () => setActive(member, !member.active),
              },
            ]}
          />,
        ])}
      />
      <Drawer
        open={editingPhone !== null}
        onOpenChange={(open) => {
          if (!open) setEditingPhone(null);
        }}
        title={editing ? `Hồ sơ: ${editing.name}` : "Thêm nhân viên"}
        description={
          editing
            ? `${STAFF_POSITION_LABEL[editing.position]} · ${STAFF_TYPE_LABEL[editing.type]}${editing.hasAccount ? " · Có tài khoản đăng nhập" : ""}`
            : undefined
        }
        size={DRAWER_SIZE.Large}
        formId={FORM_ID}
        submitLabel={editing ? "Lưu hồ sơ" : "Thêm nhân viên"}
      >
        {editingPhone === null ? null : (
          <StaffForm
            key={editingPhone}
            formId={FORM_ID}
            member={editing}
            onSaved={() => setEditingPhone(null)}
          />
        )}
      </Drawer>
    </>
  );
}
