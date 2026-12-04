"use client";

import { MoneyRow } from "@/components/ui/MoneyRow";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";
import { formatMoney } from "@/lib/format";
import { useDemoState, type BookingMeal } from "@/lib/demoStore";

import { estimateMeal } from "@/features/booking/lib/estimate";
import { mealTitle } from "@/features/booking/lib/mealTitle";

export function OrderSummary({ meals }: { meals: BookingMeal[] }) {
  const dishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const services = useDemoState((state) => state.services);
  const today = useToday();
  const settings = useBusinessSettings();
  const estimates = meals.map((meal) =>
    estimateMeal(meal, { dishes, menuSets, services }, today, settings)
  );
  const total = estimates.reduce(
    (sum, estimate) => sum + (estimate.price?.total ?? 0),
    0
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
              : "Chưa đủ thông tin"
          }
        />
      ))}
      <MoneyRow label="Tổng" value={formatMoney(total)} total />
      <p className="text-small text-soft">
        Chưa gồm phí vận chuyển, tính sau khi khảo sát. Khách đăng ký sau bằng
        cùng SĐT sẽ thấy đơn này.
      </p>
    </aside>
  );
}
