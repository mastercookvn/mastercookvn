"use client";

import { useRef, useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { newIdempotencyKey } from "@/lib/api/client";
import { handleEquipmentDamage } from "@/lib/api/equipment";
import { ApiError, apiErrorMessage } from "@/lib/api/error";
import type { components } from "@/lib/api/schema";

import type { EquipmentStockView } from "../../lib/useEquipment";

type DamageAction = components["schemas"]["EquipmentDamageAction"];

const DAMAGE_ACTION = {
  Restore: "RESTORE",
  Dispose: "DISPOSE",
} as const satisfies Record<string, DamageAction>;

const DAMAGE_ACTION_LABEL: Record<DamageAction, string> = {
  [DAMAGE_ACTION.Restore]: "Phục hồi về sẵn sàng",
  [DAMAGE_ACTION.Dispose]: "Loại bỏ khỏi sở hữu",
};

export function DamageHandlingForm({
  formId,
  item,
  onSaved,
}: {
  formId: string;
  item: EquipmentStockView;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const idempotencyKey = useRef(newIdempotencyKey());
  const [action, setAction] = useState<DamageAction>(DAMAGE_ACTION.Restore);
  const [quantityText, setQuantityText] = useState("");
  const [reason, setReason] = useState("");
  const [submitted, setSubmitted] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const damaged = item.damagedQuantity ?? 0;
  const quantity = Number(quantityText.replace(/\D/g, "")) || 0;
  const quantityError =
    quantity <= 0
      ? "Nhập số lượng"
      : quantity > damaged
        ? `Không vượt lượng hư hiện có (${damaged})`
        : null;
  const reasonError = reason.trim() ? null : "Nhập lý do";

  const save = async () => {
    setSubmitted(true);
    setSubmitError(null);
    if (quantityError || reasonError) return;
    try {
      await handleEquipmentDamage(
        item.equipmentTypeId ?? "",
        idempotencyKey.current,
        {
          action,
          quantity,
          reason: reason.trim(),
          occurredAt: new Date().toISOString(),
        }
      );
      showToast(
        `${DAMAGE_ACTION_LABEL[action]}: ${quantity} ${item.unit} ${item.name?.toLowerCase()}`
      );
      onSaved();
    } catch (error) {
      if (error instanceof ApiError && error.status < 500) {
        idempotencyKey.current = newIdempotencyKey();
      }
      setSubmitError(apiErrorMessage(error));
    }
  };

  return (
    <form
      id={formId}
      className="l-stack"
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        void save();
      }}
    >
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <SelectField
        id="damage-action"
        label="Cách xử lý"
        options={Object.values(DAMAGE_ACTION).map((value) => ({
          value,
          label: DAMAGE_ACTION_LABEL[value],
        }))}
        value={action}
        onValueChange={(value) => setAction(value as DamageAction)}
      />
      <TextField
        id="damage-quantity"
        label={`Số lượng (${item.unit})`}
        inputMode="numeric"
        value={quantityText}
        onChange={(event) => setQuantityText(event.target.value)}
        error={submitted ? quantityError : null}
        hint={`Đang hư ${damaged} ${item.unit}.`}
      />
      <TextField
        id="damage-reason"
        label="Lý do"
        placeholder="Đã vá men, dùng lại được"
        value={reason}
        onChange={(event) => setReason(event.target.value)}
        error={submitted ? reasonError : null}
      />
    </form>
  );
}
