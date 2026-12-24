"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import {
  LIVE_VALIDATION_MODE,
  personNameSchema,
  phoneSchema,
  toLocalPhone,
} from "@/lib/validation";
import { readDemoState } from "@/lib/demoStore";
import { saveStaffMember } from "@/lib/remote/catalog";
import {
  STAFF_POSITION,
  STAFF_POSITIONS,
  STAFF_POSITION_LABEL,
  STAFF_TYPE,
  STAFF_TYPES,
  STAFF_TYPE_LABEL,
  type StaffPosition,
} from "@/constants/staffing";
import type { Staff } from "@/models/people";

/** UC-NS-01 2e: name and phone are required, and the phone belongs to one staff profile. */
const staffSchema = (ownPhone: string) =>
  z.object({
    name: personNameSchema,
    phone: phoneSchema.refine(
      (phone) =>
        phone === ownPhone ||
        !readDemoState().staff.some(
          (other) => toLocalPhone(other.phone) === phone
        ),
      "Trùng hồ sơ nhân sự khác"
    ),
  });

/** Add with `member` null; edit the whole profile otherwise. */
export function StaffForm({
  formId,
  member,
  onSaved,
}: {
  formId: string;
  member: Staff | null;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [type, setType] = useState<(typeof STAFF_TYPES)[number]>(
    member?.type ?? STAFF_TYPE.Temporary
  );
  const [position, setPosition] = useState(
    member?.position ?? STAFF_POSITION.Server
  );
  const ownPhone = toLocalPhone(member?.phone ?? "");
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(staffSchema(ownPhone)),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: member?.name ?? "",
      phone: member?.phone ?? "",
    },
  });

  const save = handleSubmit(async (values) => {
    const outcome = await saveStaffMember(member?.id ?? null, {
      name: values.name,
      phone: values.phone,
      type,
      position,
      active: member?.active ?? true,
    });
    if (!outcome.ok) {
      showToast(outcome.errors[0], "error");
      return;
    }
    showToast(
      member
        ? `Đã lưu hồ sơ ${values.name}`
        : `Đã thêm ${values.name}, trạng thái Đang làm`
    );
    onSaved();
  });

  return (
    <form id={formId} className="l-stack gap-5" noValidate onSubmit={save}>
      <fieldset className="form-section">
        <legend>Thông tin cơ bản</legend>
        <div className="l-grid l-grid-2">
          <TextField
            id="staff-name"
            label="Họ tên"
            autoComplete="name"
            {...register("name")}
            error={errors.name?.message}
          />
          <TextField
            id="staff-phone"
            label="Số điện thoại"
            type="tel"
            inputMode="tel"
            autoComplete="tel"
            {...register("phone")}
            error={errors.phone?.message}
          />
        </div>
      </fieldset>

      <fieldset className="form-section">
        <legend>Công việc</legend>
        <div className="l-grid l-grid-2">
          <SelectField
            id="staff-position"
            label="Vị trí"
            options={STAFF_POSITIONS.map((value) => ({
              value,
              label: STAFF_POSITION_LABEL[value],
            }))}
            value={position}
            onValueChange={(value) => setPosition(value as StaffPosition)}
          />
          <SelectField
            id="staff-type"
            label="Loại hợp đồng"
            options={STAFF_TYPES.map((value) => ({
              value,
              label: STAFF_TYPE_LABEL[value],
            }))}
            value={type}
            onValueChange={(value) =>
              setType(value as (typeof STAFF_TYPES)[number])
            }
          />
        </div>
      </fieldset>
    </form>
  );
}
