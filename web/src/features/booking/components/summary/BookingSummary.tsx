"use client";

import type { ReactNode } from "react";

import { NumberTicker } from "@/components/motion/NumberTicker";
import { Alert } from "@/components/ui/Alert";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { requiredDepositFor } from "@/lib/backend/rules";
import { formatMoney, formatPercent } from "@/lib/format";
import { type BookingMeal } from "@/lib/demoStore";

import { mealTitle } from "@/features/booking/lib/mealTitle";

import type { useBookingEstimate } from "@/features/booking/lib/useBookingEstimate";

import { EstimateStatus } from "./EstimateStatus";

export function BookingSummary({
  meals,
  quote,
  problems,
  listProblems,
  children,
}: {
  meals: BookingMeal[];
  quote: ReturnType<typeof useBookingEstimate>;
  problems: string[];
  /** Steps whose fields mark their own errors only need the count here. */
  listProblems: boolean;
  children: ReactNode;
}) {
  const settings = useBusinessSettings();
  const { estimates, total, loading, error, retry } = quote;
  const deposit = estimates.reduce(
    (sum, item) =>
      sum + (item.price ? requiredDepositFor(item.price.total, settings) : 0),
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
            item.price
              ? formatMoney(item.price.total)
              : item.errors.length
                ? "Chưa đủ thông tin"
                : "—"
          }
        />
      ))}
      <MoneyRow
        label="Tổng"
        value={total === null ? "—" : <NumberTicker value={total} />}
        total
      />
      <MoneyRow
        label={`Cọc tối thiểu ${formatPercent(settings.minimumDepositRate, 0)}`}
        value={total === null ? "—" : formatMoney(deposit)}
      />
      <EstimateStatus loading={loading} error={error} retry={retry} />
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
          {listProblems ? (
            <ul className="l-stack gap-1">
              {problems.map((problem) => (
                <li key={problem}>{problem}</li>
              ))}
            </ul>
          ) : (
            <span>
              Còn {problems.length} mục cần bổ sung. Các ô cần sửa đã được đánh
              dấu đỏ.
            </span>
          )}
        </Alert>
      ) : null}
      {children}
    </aside>
  );
}
