"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { Drawer, DRAWER_SIZE } from "@/components/ui/Drawer";
import { ExportButton } from "@/components/ui/ExportButton";
import { FilterSelect } from "@/components/ui/FilterSelect";
import { ORDER_STATUS_META } from "@/constants/labels";
import { ORDER_STATUS, type OrderStatus } from "@/constants/statuses";
import { useWorkspaceOrders } from "@/features/orders/lib/useOrders";
import { toIsoDate } from "@/lib/format";
import { ORDER_CHANNEL_LABEL } from "@/constants/orders";

import { OnBehalfOrderForm } from "../on-behalf/OnBehalfOrderForm";

import { OrderDateFilter, type DateRange } from "./OrderDateFilter";
import { OrderTable } from "./OrderTable";

const ALL_ORDERS = "ALL";

type OrderFilter = OrderStatus | typeof ALL_ORDERS;

const FILTERS: OrderFilter[] = [
  ALL_ORDERS,
  ORDER_STATUS.Pending,
  ORDER_STATUS.Accepted,
  ORDER_STATUS.Rejected,
  ORDER_STATUS.Expired,
  ORDER_STATUS.Cancelled,
];

const FORM_ID = "on-behalf-order-form";

export function OrderListPanel({ canCreate }: { canCreate: boolean }) {
  const [filter, setFilter] = useState<OrderFilter>(ALL_ORDERS);
  const [adding, setAdding] = useState(false);

  const [range, setRange] = useState<DateRange>({ from: "", to: "" });

  const orders = useWorkspaceOrders();
  const from = toIsoDate(range.from);
  const to = toIsoDate(range.to);
  const inRange = orders.filter(
    (order) =>
      (!from && !to) ||
      order.mealDetails.some((meal) => {
        const day = meal.startsAt.slice(0, 10);
        return (!from || day >= from) && (!to || day <= to);
      })
  );
  const visible =
    filter === ALL_ORDERS
      ? inRange
      : inRange.filter((order) => order.status === filter);

  return (
    <>
      <OrderTable
        orders={visible}
        resetKey={`${filter}|${range.from}|${range.to}`}
        filters={
          <>
            <FilterSelect
              label="Lọc theo trạng thái đơn"
              options={FILTERS.map((option) => ({
                value: option,
                label:
                  option === ALL_ORDERS
                    ? "Tất cả trạng thái"
                    : ORDER_STATUS_META[option].label,
                count:
                  option === ALL_ORDERS
                    ? inRange.length
                    : inRange.filter((order) => order.status === option).length,
              }))}
              value={filter}
              onChange={setFilter}
            />
            <OrderDateFilter range={range} onChange={setRange} />
          </>
        }
        actions={
          <>
            <ExportButton
              title="Danh sách đơn đặt tiệc"
              columns={[
                "Mã đơn",
                "Khách hàng",
                "Số điện thoại",
                "Số bữa",
                "Ngày tiệc đầu tiên",
                "Kênh đặt",
                "Tổng tiền (đồng)",
                "Trạng thái",
              ]}
              rows={visible.map((order) => [
                order.code,
                order.customer,
                order.phone,
                order.meals,
                order.firstDate,
                ORDER_CHANNEL_LABEL[order.channel],
                order.total,
                ORDER_STATUS_META[order.status].label,
              ])}
            />
            {canCreate ? (
              <AddButton onClick={() => setAdding(true)}>
                Tạo đơn đặt hộ
              </AddButton>
            ) : null}
          </>
        }
      />
      <Drawer
        open={adding}
        onOpenChange={setAdding}
        title="Tạo đơn đặt hộ khách"
        size={DRAWER_SIZE.Large}
        formId={FORM_ID}
        submitLabel="Tạo đơn"
      >
        {adding ? (
          <OnBehalfOrderForm
            formId={FORM_ID}
            onSaved={() => setAdding(false)}
          />
        ) : null}
      </Drawer>
    </>
  );
}
