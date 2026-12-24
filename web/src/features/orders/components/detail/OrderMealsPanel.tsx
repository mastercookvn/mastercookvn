"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { tableSetupLabel } from "@/constants/booking";
import { Alert } from "@/components/ui/Alert";
import { MealPriceBreakdown } from "@/components/ui/MealPriceBreakdown";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { formatInstantDate, formatInstantTime } from "@/lib/backend/rules";
import { formatNumber } from "@/lib/format";

import { useWorkspaceOrder } from "@/features/orders/lib/useOrders";

export function OrderMealsPanel({ code }: { code: string }) {
  const order = useWorkspaceOrder(code);
  const { offset, pageItems, pagination } = usePagination(
    order?.mealDetails ?? [],
    PAGE_SIZE.MealCards
  );
  if (!order) return null;

  return (
    <>
      {order.order.rejectionReason ? (
        <Alert tone="error">Lý do từ chối: {order.order.rejectionReason}</Alert>
      ) : null}
      {order.order.note ? (
        <Alert tone="info">Khách ghi chú: {order.order.note}</Alert>
      ) : null}
      <div className="page-stack">
        {pageItems.map((meal, index) => (
          <section key={meal.id} className="card order-meal">
            <div className="order-meal-head">
              <h3 className="card-title card-title-flush">
                Bữa {offset + index + 1}: {meal.name || meal.eventType}
              </h3>
              <StatusBadge domain="meal" status={meal.status} />
            </div>
            <dl className="fact-grid">
              <div>
                <dt>Thời gian</dt>
                <dd>
                  {formatInstantDate(meal.startsAt)}
                  <small>
                    {formatInstantTime(meal.startsAt)}–
                    {formatInstantTime(meal.endsAt)}
                  </small>
                </dd>
              </div>
              <div>
                <dt>Quy mô</dt>
                <dd>
                  {meal.servingTables} bàn ăn
                  <small>
                    {tableSetupLabel(meal.setupTables)}
                    {meal.originalServingTables !== meal.servingTables
                      ? `, ký ban đầu ${meal.originalServingTables} bàn`
                      : null}
                  </small>
                </dd>
              </div>
              <div>
                <dt>Khảo sát</dt>
                <dd>
                  {meal.survey
                    ? `Cách ${formatNumber(meal.survey.distanceKm)} km`
                    : "Chưa khảo sát"}
                </dd>
              </div>
              <div className="is-wide">
                <dt>Địa điểm</dt>
                <dd>
                  {meal.address}
                  {meal.name ? <small>{meal.eventType}</small> : null}
                </dd>
              </div>
              <div className="is-wide">
                <dt>{meal.menuSetName ?? "Thực đơn"}</dt>
                <dd>{meal.dishes.map((dish) => dish.name).join(", ")}</dd>
              </div>
              {meal.services.length ? (
                <div className="is-wide">
                  <dt>Dịch vụ</dt>
                  <dd>
                    {meal.services
                      .map(
                        (line) => `${line.name} × ${line.quantity} ${line.unit}`
                      )
                      .join(", ")}
                  </dd>
                </div>
              ) : null}
            </dl>
            <div className="order-meal-price">
              <MealPriceBreakdown price={meal.price} />
            </div>
          </section>
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang bữa tiệc" />
    </>
  );
}
