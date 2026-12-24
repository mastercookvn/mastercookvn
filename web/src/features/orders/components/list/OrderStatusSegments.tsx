"use client";

import { ORDER_STATUS_META } from "@/constants/labels";
import type { OrderStatus } from "@/constants/statuses";
import { Select } from "@/components/ui/Select";

export type OrderFilter = OrderStatus | "ALL";

export function OrderStatusSegments({
  options,
  active,
  counts,
  onChange,
}: {
  options: OrderFilter[];
  active: OrderFilter;
  counts: Record<string, number>;
  onChange: (filter: OrderFilter) => void;
}) {
  return (
    <div className="order-status-filter">
      <label htmlFor="order-status">Trạng thái đơn</label>
      <Select
        id="order-status"
        options={options.map((option) => ({
          value: option,
          label: `${option === "ALL" ? "Tất cả" : ORDER_STATUS_META[option].label} · ${counts[option]}`,
        }))}
        value={active}
        onValueChange={(value) => onChange(value as OrderFilter)}
      />
    </div>
  );
}
