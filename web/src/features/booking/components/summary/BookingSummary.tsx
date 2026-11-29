"use client";

import type { ReactNode } from "react";

import { NumberTicker } from "@/components/motion/NumberTicker";
import { Alert } from "@/components/ui/Alert";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { formatMoney } from "@/lib/format";
import { type BookingMeal } from "@/lib/demoStore";

import { mealTitle } from "@/features/booking/lib/mealTitle";

import {
  MINIMUM_DEPOSIT_RATE,
  type MealEstimate,
} from "@/features/booking/lib/estimate";

export function BookingSummary({
  meals,
  estimates,
  problems,
  children,
}: {
  meals: BookingMeal[];
  estimates: MealEstimate[];
  problems: string[];
  children: ReactNode;
}) {
  const total = estimates.reduce(
    (sum, item) => sum + (item.price?.total ?? 0),
    0
  );
  const warnings = estimates.flatMap((item, index) =>
    item.warnings.map((warning) => `Bữa ${index + 1}: ${warning}`)
  );

  return (
    <aside className="card l-stack sticky-side">
      <h3 className="card-title card-title-flush">Tạm tính</h3>
      {estimates.map((item, index) => (
        <MoneyRow
          key={index}
          label={mealTitle(meals[index], `Bữa ${index + 1}`)}
          value={
            item.price ? formatMoney(item.price.total) : "Chưa đủ thông tin"
          }
        />
      ))}
      <MoneyRow label="Tổng" value={<NumberTicker value={total} />} total />
      <MoneyRow
        label={`Cọc tối thiểu ${MINIMUM_DEPOSIT_RATE * 100}%`}
        value={formatMoney(total * MINIMUM_DEPOSIT_RATE)}
      />
      <p className="text-small text-soft">
        Đây là giá dự kiến, chưa gồm phí vận chuyển. Giá chính thức được ghi
        trong hợp đồng.
      </p>
      {warnings.length ? (
        <Alert tone="wait">
          <ul className="l-stack gap-1">
            {warnings.map((warning) => (
              <li key={warning}>{warning}</li>
            ))}
          </ul>
        </Alert>
      ) : null}
      {problems.length ? (
        <Alert tone="error">
          <ul className="l-stack gap-1">
            {problems.map((problem) => (
              <li key={problem}>{problem}</li>
            ))}
          </ul>
        </Alert>
      ) : null}
      {children}
    </aside>
  );
}
