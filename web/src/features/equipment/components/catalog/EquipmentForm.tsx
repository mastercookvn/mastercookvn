"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import {
  EQUIPMENT_BASES,
  EQUIPMENT_BASIS,
  EQUIPMENT_BASIS_LABEL,
  type EquipmentBasis,
} from "@/constants/equipment";
import { createEquipmentType, updateEquipmentType } from "@/lib/api/equipment";
import { apiErrorMessage, applyFieldErrors } from "@/lib/api/error";
import { formatNumber } from "@/lib/format";
import {
  amountTextSchema,
  LIVE_VALIDATION_MODE,
  requiredTextSchema,
} from "@/lib/validation";

import type { EquipmentTypeView } from "../../lib/useEquipment";

const MAX_RESERVE_PERCENT = 100;

const parseDecimal = (text: string) => Number(text.replace(",", "."));

/** Rate and reserve are ignored on the manual basis, so they are optional here. */
const equipmentSchema = z.object({
  name: requiredTextSchema("tên dụng cụ"),
  unit: requiredTextSchema("đơn vị"),
  rate: z.string().trim(),
  reserve: z.string().trim(),
  minimum: amountTextSchema("Nhập tồn tối thiểu"),
  compensation: amountTextSchema("Nhập giá bồi thường"),
  active: z.boolean(),
});

type EquipmentFormValues = z.input<typeof equipmentSchema>;

export function EquipmentForm({
  formId,
  item,
  onSaved,
}: {
  formId: string;
  item: EquipmentTypeView | null;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [basis, setBasis] = useState<EquipmentBasis>(
    item?.basis ?? EQUIPMENT_BASIS.Person
  );
  const [submitError, setSubmitError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<EquipmentFormValues, unknown, z.output<typeof equipmentSchema>>({
    resolver: zodResolver(equipmentSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: item?.name ?? "",
      unit: item?.unit ?? "cái",
      rate:
        item?.rate === undefined ? "1" : String(item.rate).replace(".", ","),
      reserve:
        item?.reserveRate === undefined
          ? ""
          : String(Math.round(item.reserveRate * 100)),
      minimum: item ? formatNumber(item.minimumQuantity ?? 0) : "",
      compensation: item ? formatNumber(item.compensationUnitPrice ?? 0) : "",
      active: item?.active ?? true,
    },
  });
  const manual = basis === EQUIPMENT_BASIS.Manual;

  const save = handleSubmit(async (values) => {
    setSubmitError(null);
    const rate = parseDecimal(values.rate);
    if (!manual && !(rate > 0)) {
      setError("rate", { message: "Định mức lớn hơn 0" });
      return;
    }
    const reservePercent = parseDecimal(values.reserve);
    if (
      !manual &&
      values.reserve !== "" &&
      !(reservePercent >= 0 && reservePercent <= MAX_RESERVE_PERCENT)
    ) {
      setError("reserve", { message: "Dự trù từ 0 đến 100%" });
      return;
    }
    const body = {
      name: values.name,
      unit: values.unit,
      basis,
      rate: manual ? undefined : rate,
      reserveRate:
        manual || values.reserve === "" ? undefined : reservePercent / 100,
      minimumQuantity: values.minimum,
      compensationUnitPrice: values.compensation,
      active: values.active,
    };
    try {
      if (item) {
        await updateEquipmentType(item.id ?? "", body);
        showToast(`Đã lưu ${values.name}`);
      } else {
        await createEquipmentType(body);
        showToast(`Đã thêm ${values.name}. Nhập mua để có tồn kho.`);
      }
      onSaved();
    } catch (error) {
      if (!applyFieldErrors(error, setError)) {
        setSubmitError(apiErrorMessage(error));
      }
    }
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <div className="l-grid l-grid-2">
        <TextField
          id="equipment-name"
          label="Tên dụng cụ"
          {...register("name")}
          error={errors.name?.message}
        />
        <TextField
          id="equipment-unit"
          label="Đơn vị"
          {...register("unit")}
          error={errors.unit?.message}
        />
        <SelectField
          id="equipment-basis"
          label="Cơ sở định mức"
          options={EQUIPMENT_BASES.map((value) => ({
            value,
            label: EQUIPMENT_BASIS_LABEL[value],
          }))}
          value={basis}
          onValueChange={(value) => setBasis(value as EquipmentBasis)}
        />
        {manual ? null : (
          <>
            <TextField
              id="equipment-rate"
              label={`Định mức / ${EQUIPMENT_BASIS_LABEL[basis].toLowerCase()}`}
              inputMode="decimal"
              {...register("rate")}
              error={errors.rate?.message}
            />
            <TextField
              id="equipment-reserve"
              label="Dự trù (%)"
              inputMode="numeric"
              {...register("reserve")}
              error={errors.reserve?.message}
              hint="Để trống để dùng tỉ lệ dự trù mặc định trong tham số nghiệp vụ."
            />
          </>
        )}
        <TextField
          id="equipment-minimum"
          label="Tồn tối thiểu"
          inputMode="numeric"
          {...register("minimum")}
          error={errors.minimum?.message}
        />
        <TextField
          id="equipment-compensation"
          label="Giá bồi thường (đ)"
          inputMode="numeric"
          {...register("compensation")}
          error={errors.compensation?.message}
          hint="Giá mới không đổi hợp đồng đã phát hành."
        />
      </div>
      {item ? (
        <CheckboxLabel {...register("active")}>Đang sử dụng</CheckboxLabel>
      ) : null}
    </form>
  );
}
