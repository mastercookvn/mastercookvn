"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { TextField } from "@/components/ui/TextField";
import { ROUTES } from "@/constants/routes";
import {
  LIVE_VALIDATION_MODE,
  phoneSchema,
  requiredTextSchema,
} from "@/lib/validation";

import { OrderCard } from "@/features/account/components/orders/OrderCard";
import { useCustomerOrders } from "@/features/account/lib/useCustomerOrders";

/** Codes are matched without case or spaces, as customers copy or retype them. */
const normalizeCode = (code: string) => code.replace(/\s/g, "").toLowerCase();

const lookupSchema = z.object({
  phone: phoneSchema,
  code: requiredTextSchema("mã đơn").transform(normalizeCode),
});

export function OrderLookupForm() {
  const orders = useCustomerOrders();
  const [wanted, setWanted] = useState<z.infer<typeof lookupSchema> | null>(
    null
  );
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(lookupSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { phone: "", code: "" },
  });

  const lookUp = handleSubmit(setWanted);

  const found = wanted
    ? orders.find(
        (order) =>
          [order.orderCode, order.contractNumber].some(
            (code) => code && normalizeCode(code) === wanted.code
          ) && phoneSchema.safeParse(order.phone).data === wanted.phone
      )
    : undefined;

  return (
    <div className="lookup">
      <form className="card l-stack lookup-form" noValidate onSubmit={lookUp}>
        <TextField
          id="lookup-phone"
          label="Số điện thoại"
          type="tel"
          autoComplete="tel"
          placeholder="09xx xxx xxx"
          inputMode="tel"
          {...register("phone")}
          error={errors.phone?.message}
        />
        <TextField
          id="lookup-code"
          label="Mã đơn"
          hint="Có trên từng đơn trong trang tài khoản."
          {...register("code")}
          error={errors.code?.message}
        />
        <Button type="submit" variant="primary">
          Tra cứu
        </Button>
      </form>

      <div className="l-stack" aria-live="polite">
        {wanted && !found ? (
          <Alert tone="error">
            Không tìm thấy đơn. Hãy kiểm tra lại, hoặc gọi cho chúng tôi để được
            hỗ trợ.
          </Alert>
        ) : null}
        {found ? <OrderCard order={found} /> : null}
        {wanted ? null : (
          <div className="lookup-hint">
            <b>Không nhớ mã đơn?</b>
            <p>Tất cả đơn đặt bằng số của bạn đều có trong trang tài khoản.</p>
            <ButtonLink href={ROUTES.account}>Xem đơn của tôi</ButtonLink>
          </div>
        )}
      </div>
    </div>
  );
}
