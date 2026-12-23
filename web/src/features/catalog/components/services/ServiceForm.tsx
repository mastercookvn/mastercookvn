"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { TextareaField } from "@/components/ui/TextareaField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { formatNumber } from "@/lib/format";
import {
  amountTextSchema,
  LIVE_VALIDATION_MODE,
  parseAmountText,
  requiredTextSchema,
} from "@/lib/validation";
import type { Service } from "@/models/catalog";
import { readDemoState } from "@/lib/demoStore";
import { saveService } from "@/lib/remote/catalog";

const serviceSchema = (ownId: string | undefined) =>
  z.object({
    name: requiredTextSchema("tên dịch vụ").refine(
      (name) =>
        !readDemoState().services.some(
          (other) =>
            other.id !== ownId &&
            other.name.toLowerCase() === name.toLowerCase()
        ),
      "Đã có dịch vụ cùng tên"
    ),
    description: z.string().trim(),
    unit: requiredTextSchema("đơn vị tính"),
    price: amountTextSchema("Nhập đơn giá"),
  });

export function ServiceForm({
  formId,
  service,
  onSaved,
}: {
  formId: string;
  service: Service | null;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(serviceSchema(service?.id)),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: service?.name ?? "",
      description: service?.description ?? "",
      unit: service?.unit ?? "gói",
      price: service ? formatNumber(service.price) : "",
    },
  });

  const save = handleSubmit(async (values) => {
    const outcome = await saveService(service?.id ?? null, {
      name: values.name,
      description: values.description,
      unit: values.unit,
      unitPrice: values.price,
      active: service?.active !== false,
    });
    if (!outcome.ok) {
      showToast(outcome.errors[0], "error");
      return;
    }
    showToast(
      service ? `Đã lưu ${values.name}` : `Đã thêm dịch vụ ${values.name}`
    );
    onSaved();
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      <TextField
        id="service-name"
        label="Tên dịch vụ"
        placeholder="Ban nhạc acoustic"
        {...register("name")}
        error={errors.name?.message}
      />
      <TextareaField
        id="service-description"
        label="Mô tả"
        {...register("description")}
      />
      <div className="l-grid l-grid-2">
        <TextField
          id="service-unit"
          label="Đơn vị tính"
          {...register("unit")}
          error={errors.unit?.message}
        />
        <TextField
          id="service-price"
          label="Đơn giá (đ)"
          inputMode="numeric"
          {...register("price", {
            onChange: (event) =>
              setValue(
                "price",
                formatNumber(parseAmountText(event.target.value))
              ),
          })}
          error={errors.price?.message}
        />
      </div>
    </form>
  );
}
