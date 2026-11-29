"use client";

import { useState } from "react";

import { Dialog } from "@/components/ui/Dialog";
import { TextareaField } from "@/components/ui/TextareaField";
import { useToast } from "@/components/ui/Toast";
import { rejectOrder } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";

import type { WorkspaceOrder } from "@/features/orders/lib/useOrders";

export function RejectOrderDialog({
  order,
  open,
  onOpenChange,
}: {
  order: WorkspaceOrder;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const [reason, setReason] = useState("");
  const showToast = useToast();
  const session = useSession();

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Từ chối đơn ${order.code}`}
      confirmLabel="Từ chối đơn"
      confirmVariant="danger"
      confirmDisabled={reason.trim() === ""}
      onConfirm={() => {
        const outcome = dispatch(
          rejectOrder,
          { orderId: order.order.id, reason },
          session?.name ?? "Tư vấn"
        );
        showToast(
          outcome.ok ? "Đã từ chối đơn" : outcome.errors.join(" "),
          outcome.ok ? "info" : "error"
        );
      }}
    >
      <TextareaField
        id="reject-reason"
        label="Lý do từ chối (bắt buộc)"
        placeholder="Ví dụ: trùng lịch tài nguyên ngày 14/12."
        value={reason}
        onChange={(event) => setReason(event.target.value)}
      />
    </Dialog>
  );
}
