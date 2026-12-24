"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { formatInstant } from "@/lib/backend/rules";

import { useAcceptanceChecks } from "@/features/orders/lib/acceptance";
import { useWorkspaceOrder } from "@/features/orders/lib/useOrders";
import type { WorkspaceOrder } from "@/features/orders/lib/useOrders";

import { EquipmentCapacityTable } from "./EquipmentCapacityTable";
import { StaffCapacityTable } from "./StaffCapacityTable";

function Capacity({ order }: { order: WorkspaceOrder }) {
  const { capacity, checked, error } = useAcceptanceChecks(order);
  const { offset, pageItems, pagination } = usePagination(
    order.mealDetails,
    PAGE_SIZE.MealCards
  );

  return (
    <>
      <p className="text-soft text-small">
        {error ??
          (checked
            ? "Máy chủ tính cùng mọi bữa đang giữ chồng giờ và các bữa khác của đơn này."
            : "Kiểm tra được khi đơn còn chờ và mọi bữa đã khảo sát.")}
      </p>
      <div className="page-stack">
        {pageItems.map((meal, index) => (
          <section key={meal.id} className="l-stack gap-2">
            <h3 className="card-title card-title-flush">
              Bữa {offset + index + 1}, {formatInstant(meal.startsAt)}
            </h3>
            {meal.equipmentStartsAt ? null : (
              <p className="text-small text-soft">
                Chưa có khung dụng cụ, tạm dùng giờ phục vụ. Nhập ở tab Khảo
                sát.
              </p>
            )}
            <EquipmentCapacityTable
              rows={capacity.equipment.filter((row) => row.mealId === meal.id)}
            />
            <StaffCapacityTable
              rows={capacity.staff.filter((row) => row.mealId === meal.id)}
            />
          </section>
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang bữa tiệc" />
    </>
  );
}

export function CapacityCheck({ code }: { code: string }) {
  const order = useWorkspaceOrder(code);
  return order ? <Capacity order={order} /> : null;
}
