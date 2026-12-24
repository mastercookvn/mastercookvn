"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { tableSetupLabel } from "@/constants/booking";
import { MealPriceBreakdown } from "@/components/ui/MealPriceBreakdown";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { formatInstant, formatInstantTime } from "@/lib/backend/rules";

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
        <p className="card text-small">
          <b>Lý do từ chối:</b> {order.order.rejectionReason}
        </p>
      ) : null}
      {order.order.note ? (
        <p className="card text-small">
          <b>Ghi chú của khách:</b> {order.order.note}
        </p>
      ) : null}
      <div className="page-stack">
        {pageItems.map((meal, index) => (
          <section key={meal.id} className="card">
            <div className="l-between mb-1.5">
              <h3 className="card-title card-title-flush">
                Bữa {offset + index + 1}: {meal.name || meal.eventType}
              </h3>
              <StatusBadge domain="meal" status={meal.status} />
            </div>
            <div className="order-meal-facts">
              <dl className="fact-list">
                <div>
                  <dt>Thời gian</dt>
                  <dd>
                    {formatInstant(meal.startsAt)}–
                    {formatInstantTime(meal.endsAt)}
                  </dd>
                </div>
                <div>
                  <dt>Loại tiệc, địa chỉ</dt>
                  <dd>
                    {meal.eventType} · {meal.address}
                  </dd>
                </div>
                <div>
                  <dt>Quy mô</dt>
                  <dd>
                    {meal.servingTables} bàn ăn (ký ban đầu{" "}
                    {meal.originalServingTables}) ·{" "}
                    {tableSetupLabel(meal.setupTables).toLowerCase()}
                  </dd>
                </div>
                <div>
                  <dt>Thực đơn</dt>
                  <dd>
                    {meal.menuSetName ? `${meal.menuSetName}: ` : ""}
                    {meal.dishes.map((dish) => dish.name).join(", ")}
                  </dd>
                </div>
                {meal.services.length ? (
                  <div>
                    <dt>Dịch vụ</dt>
                    <dd>
                      {meal.services
                        .map(
                          (line) =>
                            `${line.name} × ${line.quantity} ${line.unit}`
                        )
                        .join(", ")}
                    </dd>
                  </div>
                ) : null}
                <div>
                  <dt>Khảo sát</dt>
                  <dd>
                    {meal.survey
                      ? `${meal.survey.distanceKm} km`
                      : "Chưa khảo sát"}
                  </dd>
                </div>
              </dl>
              <div>
                <MealPriceBreakdown price={meal.price} />
              </div>
            </div>
          </section>
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang bữa tiệc" />
    </>
  );
}
