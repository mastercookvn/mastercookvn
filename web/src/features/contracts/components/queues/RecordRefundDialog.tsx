"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog } from "@/components/ui/Dialog";
import { PhotoGalleryField } from "@/components/ui/PhotoGalleryField";
import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import {
  PAYMENT_METHOD,
  PAYMENT_METHOD_OPTIONS,
  type PaymentMethod,
} from "@/constants/payment";
import { recordRefund } from "@/lib/backend/actions";
import { dispatch, nowInstant, useSession } from "@/lib/backend/client";
import { formatInstant, toInstant } from "@/lib/backend/rules";
import { formatMoney, formatNumber } from "@/lib/format";

const parseAmount = (text: string) => Number(text.replace(/\D/g, "")) || 0;

/** UC-HD-07: a new refund transaction for one meal, with receipt evidence. */
export function RecordRefundDialog({
  contractId,
  mealId,
  remaining,
}: {
  contractId: string;
  mealId: string;
  remaining: number;
}) {
  const showToast = useToast();
  const session = useSession();
  const [open, setOpen] = useState(false);
  const [amountText, setAmountText] = useState(formatNumber(remaining));
  const [method, setMethod] = useState<PaymentMethod>(
    PAYMENT_METHOD.BankTransfer
  );
  const [paidAt, setPaidAt] = useState(() => formatInstant(nowInstant()));
  const [evidence, setEvidence] = useState<string[]>([]);
  const amount = parseAmount(amountText);
  const [date, time] = paidAt.trim().split(/\s+/);
  const occurredAt = date && time ? toInstant(date, time) : null;

  return (
    <>
      <Button size="sm" variant="primary" onClick={() => setOpen(true)}>
        Ghi hoàn tiền
      </Button>
      <Dialog
        open={open}
        onOpenChange={setOpen}
        title="Ghi nhận hoàn tiền"
        confirmLabel="Ghi giao dịch hoàn"
        confirmDisabled={
          amount <= 0 || amount > remaining || !evidence.length || !occurredAt
        }
        onConfirm={() => {
          if (!occurredAt) return;
          const outcome = dispatch(
            recordRefund,
            {
              contractId,
              method,
              occurredAt,
              evidence,
              allocations: [{ mealId, amount }],
            },
            session?.name ?? "Kế toán"
          );
          showToast(
            outcome.ok
              ? `Đã ghi hoàn ${formatMoney(amount)}`
              : outcome.errors[0],
            outcome.ok ? "success" : "error"
          );
          if (outcome.ok) setEvidence([]);
        }}
      >
        <TextField
          id={`refund-amount-${mealId}`}
          label="Số tiền đã hoàn (đ)"
          inputMode="numeric"
          value={amountText}
          onChange={(event) =>
            setAmountText(formatNumber(parseAmount(event.target.value)))
          }
          error={
            amount > remaining
              ? `Không vượt số còn phải hoàn ${formatMoney(remaining)}`
              : null
          }
          hint={`Còn phải hoàn ${formatMoney(remaining)}. Hoàn nhiều lần được.`}
        />
        <SelectField
          id={`refund-method-${mealId}`}
          label="Phương thức"
          options={PAYMENT_METHOD_OPTIONS}
          value={method}
          onValueChange={(value) => setMethod(value as PaymentMethod)}
        />
        <TextField
          id={`refund-date-${mealId}`}
          label="Thời điểm hoàn"
          hint="dd/MM/yyyy HH:mm"
          value={paidAt}
          onChange={(event) => setPaidAt(event.target.value)}
        />
        <PhotoGalleryField
          id={`refund-evidence-${mealId}`}
          label="Biên nhận hoặc ảnh chuyển khoản (bắt buộc)"
          photos={evidence}
          onChange={setEvidence}
          max={5}
        />
      </Dialog>
    </>
  );
}
