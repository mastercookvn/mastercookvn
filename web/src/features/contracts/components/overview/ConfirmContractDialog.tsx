"use client";

import { Dialog as BaseDialog } from "@base-ui/react/dialog";
import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { useToast } from "@/components/ui/Toast";
import type { Contract } from "@/models/contracts";
import { updateDemoState } from "@/lib/demoStore";

import { ISSUED_CONTRACT_VERSION } from "@/features/contracts/lib/contractState";

const now = () =>
  new Date().toLocaleString("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });

/** BR08, UC-HD-02: the signed-in account agrees to the issued version. No OTP, no drawn or digital signature. */
export function ConfirmContractDialog({
  contract,
  open,
  onOpenChange,
}: {
  contract: Contract;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const showToast = useToast();
  const [agreed, setAgreed] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  const container =
    typeof document === "undefined"
      ? undefined
      : (document.querySelector<HTMLElement>("[data-surface]") ?? undefined);

  const confirm = () => {
    setSubmitted(true);
    if (!agreed) return;
    updateDemoState({
      contractConfirmed: true,
      contractConfirmation: {
        accountName: contract.customerName,
        accountPhone: contract.customerPhone,
        version: ISSUED_CONTRACT_VERSION,
        confirmedAt: now(),
      },
    });
    showToast("Đã đồng ý hợp đồng. Tiếp theo, bạn đặt cọc.");
    onOpenChange(false);
  };

  return (
    <BaseDialog.Root open={open} onOpenChange={onOpenChange}>
      <BaseDialog.Portal container={container}>
        <BaseDialog.Backdrop className="dialog-backdrop" />
        <BaseDialog.Popup className="dialog">
          <BaseDialog.Title className="dialog-title">
            Đồng ý hợp đồng
          </BaseDialog.Title>
          <BaseDialog.Description className="text-small text-soft">
            Chúng tôi sẽ ghi lại tài khoản và thời điểm bạn đồng ý.
          </BaseDialog.Description>
          <div className="l-stack gap-1">
            <MoneyRow label="Tài khoản" value={contract.customerName} />
            <MoneyRow label="Số điện thoại" value={contract.customerPhone} />
          </div>
          <CheckboxLabel
            checked={agreed}
            onChange={(event) => setAgreed(event.target.checked)}
          >
            Tôi đã đọc và đồng ý với nội dung, giá, điều khoản đặt cọc và hủy
            của hợp đồng.
          </CheckboxLabel>
          {submitted && !agreed ? (
            <span className="field-error">Vui lòng đánh dấu đồng ý</span>
          ) : null}
          <div className="l-row justify-end">
            <BaseDialog.Close className="btn">Để sau</BaseDialog.Close>
            <Button variant="primary" onClick={confirm}>
              Đồng ý
            </Button>
          </div>
        </BaseDialog.Popup>
      </BaseDialog.Portal>
    </BaseDialog.Root>
  );
}
