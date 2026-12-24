"use client";

import { useState } from "react";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { EmptyState } from "@/components/ui/EmptyState";
import { SearchField } from "@/components/ui/SearchField";
import { ROUTES } from "@/constants/routes";

import {
  ORDER_GROUP,
  matchesOrder,
  useCustomerOrders,
  type OrderGroup,
} from "@/features/account/lib/useCustomerOrders";

import { CustomerNotices } from "./CustomerNotices";
import { OrderCard } from "./OrderCard";

const ALL = "all";

const FILTERS: { value: OrderGroup | typeof ALL; label: string }[] = [
  { value: ALL, label: "Tất cả" },
  { value: ORDER_GROUP.Open, label: "Đang xử lý" },
  { value: ORDER_GROUP.Done, label: "Đã hoàn tất" },
];

export function OrderList({ phone }: { phone: string }) {
  const orders = useCustomerOrders(phone);
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState<OrderGroup | typeof ALL>(ALL);

  const shown = orders.filter(
    (order) =>
      (filter === ALL || order.group === filter) && matchesOrder(order, query)
  );
  const { pageItems, pagination } = usePagination(shown, PAGE_SIZE.OrderCards, {
    resetKey: `${filter}:${query}`,
  });

  return (
    <>
      <CustomerNotices phone={phone} />
      <div className="customer-filter-bar">
        <SearchField
          id="customer-order-search"
          label="Tìm đơn"
          placeholder="Tìm theo tên bữa hoặc ngày tiệc"
          value={query}
          onChange={setQuery}
        />
        <div
          className="segmented customer-filter-options"
          role="group"
          aria-label="Lọc theo trạng thái"
        >
          {FILTERS.map((item) => (
            <button
              key={item.value}
              type="button"
              aria-pressed={filter === item.value}
              onClick={() => setFilter(item.value)}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>
      {shown.length === 0 ? (
        <EmptyState>
          <p className="text-soft">
            {query.trim()
              ? `Không có đơn nào khớp “${query.trim()}”.`
              : "Chưa có đơn nào trong mục này."}
          </p>
          <ButtonLink href={ROUTES.booking}>Đặt tiệc mới</ButtonLink>
        </EmptyState>
      ) : (
        <div>
          <div className="l-stack">
            {pageItems.map((order) => (
              <OrderCard key={order.orderCode} order={order} />
            ))}
          </div>
          <Pagination {...pagination} label="Phân trang đơn của bạn" />
        </div>
      )}
    </>
  );
}
