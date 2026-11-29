"use client";

import { useFormContext, useWatch } from "react-hook-form";

import { Alert } from "@/components/ui/Alert";
import { TextField } from "@/components/ui/TextField";
import { TextareaField } from "@/components/ui/TextareaField";
import { useDemoState } from "@/lib/demoStore";
import { toLocalPhone } from "@/lib/validation";

import type { OnBehalfFields } from "./onBehalfSchema";

/** UC-DT-02 1e: a phone already on file keeps its profile name. */
export function CustomerLookupForm() {
  const {
    register,
    control,
    formState: { errors },
  } = useFormContext<OnBehalfFields>();
  const phone = useWatch({ control, name: "customerPhone" });
  const orders = useDemoState((state) => state.orders);
  const existing = orders.find(
    (order) => toLocalPhone(order.customerPhone) === toLocalPhone(phone ?? "")
  );

  return (
    <section className="card l-stack">
      <h3 className="card-title card-title-flush">Hồ sơ khách</h3>
      <div className="l-grid l-grid-2">
        <TextField
          id="behalf-phone"
          label="Số điện thoại"
          type="tel"
          inputMode="tel"
          {...register("customerPhone")}
          error={errors.customerPhone?.message}
        />
        <TextField
          id="behalf-customer-name"
          label="Họ tên"
          {...register("customerName")}
          error={errors.customerName?.message}
        />
      </div>
      {existing ? (
        <Alert tone="info">
          Số này đã có hồ sơ tên {existing.customerName}. Đơn mới sẽ dùng hồ sơ
          này; hãy xác nhận đúng người với khách.
        </Alert>
      ) : null}
      <TextareaField
        id="behalf-note"
        label="Ghi chú"
        placeholder="Ví dụ: gọi sau 18 giờ"
        {...register("note")}
      />
    </section>
  );
}
