"use client";

import { PageHeader } from "@/components/layout/workspace/PageHeader";
import { StatusBadge } from "@/components/ui/StatusBadge";

import { formatInstant } from "@/lib/backend/rules";
import { useDemoLoaded } from "@/lib/demoStore";
import { ORDER_CHANNEL_LABEL } from "@/constants/orders";

import { useWorkspaceOrder } from "@/features/orders/lib/useOrders";

export function OrderHeader({ code }: { code: string }) {
  const order = useWorkspaceOrder(code);
  const loaded = useDemoLoaded();

  if (!order) {
    return (
      <PageHeader
        title={loaded ? `Không tìm thấy đơn ${code}` : `Đơn ${code}`}
      />
    );
  }

  return (
    <PageHeader
      title={`Đơn ${order.code}`}
      status={<StatusBadge domain="order" status={order.status} />}
      meta={
        <>
          <span>{order.customer}</span>
          <span>{order.phone}</span>
          <span>Kênh {ORDER_CHANNEL_LABEL[order.channel].toLowerCase()}</span>
          <span>Tạo {formatInstant(order.order.createdAt)}</span>
        </>
      }
    />
  );
}
