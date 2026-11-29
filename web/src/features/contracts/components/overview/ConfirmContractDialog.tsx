"use client";

import { useState } from "react";

import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { Dialog } from "@/components/ui/Dialog";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { useToast } from "@/components/ui/Toast";
import { CONFIRMATION_METHOD } from "@/constants/statuses";
import { confirmContract } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import type { Contract, Order } from "@/lib/backend/types";

/** UC-HD-02: the signed-in customer agrees to this contract version; no OTP (BR08). */
export function ConfirmContractDialog({
  contract,
  order,
  open,
  onOpenChange,
}: {
  contract: Contract;
  order: Order | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const showToast = useToast();
  const session = useSession();
  const [agreed, setAgreed] = useState(false);

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title="Đồng ý hợp đồng"
      confirmLabel="Đồng ý"
      confirmDisabled={!agreed}
      onConfirm={() => {
        const outcome = dispatch(
          confirmContract,
          {
            contractId: contract.id,
            method: CONFIRMATION_METHOD.Online,
            signerName: session?.name ?? order?.customerName ?? "",
            accountPhone: session?.phone ?? order?.customerPhone ?? null,
            attachments: [],
          },
          session?.name ?? order?.customerName ?? "Khách hàng"
        );
        showToast(
          outcome.ok
            ? "Đã đồng ý hợp đồng. Tiếp theo, bạn đặt cọc."
            : outcome.errors[0],
          outcome.ok ? "success" : "error"
        );
      }}
    >
      <p className="text-small text-soft">
        Chúng tôi sẽ ghi lại tài khoản và thời điểm bạn đồng ý.
      </p>
      <MoneyRow
        label="Tài khoản"
        value={session?.name ?? order?.customerName}
      />
      <MoneyRow
        label="Số điện thoại"
        value={session?.phone ?? order?.customerPhone}
      />
      <CheckboxLabel
        checked={agreed}
        onChange={(event) => setAgreed(event.target.checked)}
      >
        Tôi đã đọc và đồng ý với nội dung, giá, điều khoản đặt cọc và hủy của
        hợp đồng.
      </CheckboxLabel>
    </Dialog>
  );
}
