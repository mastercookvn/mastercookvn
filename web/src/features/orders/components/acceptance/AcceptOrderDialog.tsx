"use client";

import { Dialog } from "@/components/ui/Dialog";
import { useToast } from "@/components/ui/Toast";
import { BUSINESS_SETTINGS } from "@/constants/settings";
import { acceptOrder } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";

import type { WorkspaceOrder } from "@/features/orders/lib/useOrders";

export function AcceptOrderDialog({
  order,
  open,
  onOpenChange,
}: {
  order: WorkspaceOrder;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const showToast = useToast();
  const session = useSession();

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Nhận đơn ${order.code}`}
      confirmLabel="Nhận đơn và phát hành hợp đồng"
      onConfirm={() => {
        const outcome = dispatch(
          acceptOrder,
          order.order.id,
          session?.name ?? "Tư vấn"
        );
        showToast(
          outcome.ok
            ? `Đã nhận đơn và phát hành hợp đồng ${outcome.value.contractNumber}`
            : outcome.errors.join(" "),
          outcome.ok ? "success" : "error"
        );
      }}
    >
      <p className="text-soft">
        Hệ thống kiểm tra lại tài nguyên, giữ tạm toàn bộ{" "}
        {order.mealDetails.length} bữa trong {BUSINESS_SETTINGS.holdHours} giờ
        và phát hành hợp đồng với giá đã chốt. Khách cần đồng ý và đặt cọc trong
        thời gian giữ chỗ.
      </p>
    </Dialog>
  );
}
