import type { ReactNode } from "react";

import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { ROUTES } from "@/constants/routes";
import { formatMoney } from "@/lib/format";
import { ORDER_CHANNEL_LABEL } from "@/constants/orders";
import { type OrderRow } from "@/models/orders";

export function OrderTable({
  orders,
  filters,
  actions,
  resetKey,
}: {
  orders: OrderRow[];
  filters: ReactNode;
  actions: ReactNode;
  resetKey: string;
}) {
  return (
    <DataTable
      label="Danh sách đơn đặt tiệc"
      alwaysShowSearch
      searchPlaceholder="Tìm mã đơn, khách, số điện thoại"
      emptyText="Không có đơn nào khớp bộ lọc."
      filters={filters}
      actions={actions}
      resetKey={resetKey}
      columns={[
        "Mã đơn",
        "Khách",
        "SĐT",
        num("Bữa"),
        "Ngày tiệc đầu",
        "Kênh",
        num("Tổng"),
        "Trạng thái",
      ]}
      rows={orders.map((order) => [
        <span key="code">{order.code}</span>,
        order.customer,
        <span key="phone" className="text-soft">
          {order.phone}
        </span>,
        order.meals,
        order.firstDate,
        <span key="channel" className="text-soft">
          {ORDER_CHANNEL_LABEL[order.channel]}
        </span>,
        formatMoney(order.total),
        <StatusBadge key="status" domain="order" status={order.status} />,
      ])}
      rowActions={orders.map((order) => ({
        href: ROUTES.workspaceOrder(order.code),
      }))}
    />
  );
}
