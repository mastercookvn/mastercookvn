"use client";

import { Dialog } from "@/components/ui/Dialog";
import { useToast } from "@/components/ui/Toast";

import { readDemoState } from "@/lib/demoStore";
import { acceptAndIssue } from "@/lib/remote/orders";

import type { WorkspaceOrder } from "@/features/orders/lib/useOrders";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export function AcceptOrderDialog({
  order,
  open,
  onOpenChange,
}: {
  order: WorkspaceOrder;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const settings = useBusinessSettings();
  const showToast = useToast();

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Nhận đơn ${order.code}`}
      confirmLabel="Nhận đơn và phát hành hợp đồng"
      onConfirm={async () => {
        const outcome = await acceptAndIssue(order.order.id);
        const contract = readDemoState().contracts.find(
          (item) => item.orderId === order.order.id
        );
        showToast(
          outcome.ok
            ? `Đã nhận đơn và phát hành hợp đồng ${contract?.number ?? ""}`
            : outcome.errors.join(" "),
          outcome.ok ? "success" : "error"
        );
      }}
    >
      <p className="text-soft">
        Hệ thống kiểm tra lại tài nguyên, giữ tạm toàn bộ{" "}
        {order.mealDetails.length} bữa trong {settings.temporaryHoldHours} giờ
        và phát hành hợp đồng với giá đã chốt. Khách cần đồng ý và đặt cọc trong
        thời gian giữ chỗ.
      </p>
    </Dialog>
  );
}
