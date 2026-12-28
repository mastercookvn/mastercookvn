"use client";

import { MoneyRow } from "@/components/ui/MoneyRow";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";
import { formatMoney } from "@/lib/format";
import { useDemoLoaded, useDemoState, type BookingMeal } from "@/lib/demoStore";

import { EstimateStatus } from "@/features/booking/components/summary/EstimateStatus";
import { mealTitle } from "@/features/booking/lib/mealTitle";
import { useBookingEstimate } from "@/features/booking/lib/useBookingEstimate";

export function OrderSummary({ meals }: { meals: BookingMeal[] }) {
  const dishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const loaded = useDemoLoaded();
  const today = useToday();
  const settings = useBusinessSettings();
  const { estimates, total, loading, error, retry } = useBookingEstimate(
    meals,
    { dishes, menuSets },
    today,
    settings,
    loaded
  );

  return (
    <aside className="card l-stack">
      <h3 className="card-title card-title-flush">Tóm tắt</h3>
      {estimates.map((estimate, index) => (
        <MoneyRow
          key={index}
          label={mealTitle(meals[index], `Bữa ${index + 1}`)}
          value={
            estimate.price
              ? formatMoney(estimate.price.total)
              : estimate.errors.length
                ? "Chưa đủ thông tin"
                : "—"
          }
        />
      ))}
      <MoneyRow
        label="Tổng"
        value={total === null ? "—" : formatMoney(total)}
        total
      />
      <EstimateStatus loading={loading} error={error} retry={retry} />
      <p className="text-small text-soft">
        Chưa gồm phí vận chuyển, tính sau khi khảo sát. Khách đăng ký sau bằng
        cùng SĐT sẽ thấy đơn này.
      </p>
    </aside>
  );
}
