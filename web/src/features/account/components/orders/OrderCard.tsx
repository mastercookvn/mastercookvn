import type { ReactNode } from "react";

import { formatMoney } from "@/lib/format";

import type { CustomerOrder } from "@/features/account/lib/useCustomerOrders";

export function OrderCard({
  order,
  actions = order.actions,
}: {
  order: CustomerOrder;
  actions?: ReactNode;
}) {
  return (
    <article className="order-card">
      <i style={{ background: order.accent }} />
      <div>
        <div className="l-between">
          <span className="text-code text-body">
            {order.eventType || "Đơn đặt tiệc"}
          </span>
          {order.badge}
        </div>
        <p className="order-card-title">{order.mealNames.join(", ")}</p>
        <p className="text-soft text-small break-all">
          Mã đơn: <span className="select-all">{order.orderCode}</span>
        </p>
        <p className="text-soft text-small">
          Ngày tiệc: {order.dates.join(", ")}
        </p>
        {order.note ? (
          <p className="text-soft text-small">{order.note}</p>
        ) : null}
        <div className="l-between">
          <span className="price text-body">{formatMoney(order.total)}</span>
          <div className="l-row gap-2">{actions}</div>
        </div>
      </div>
    </article>
  );
}
