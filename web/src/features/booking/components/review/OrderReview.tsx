"use client";

import { Button } from "@/components/ui/Button";
import { MealPriceBreakdown } from "@/components/ui/MealPriceBreakdown";
import { BOOKING_STEP, type BookingStep } from "@/constants/booking";
import { type BookingContact, type BookingMeal } from "@/lib/demoStore";

import type { MealEstimate } from "@/features/booking/lib/useBookingEstimate";

import { EstimateMealSummary } from "./EstimateMealSummary";

const MEAL_EDITS = [
  { step: BOOKING_STEP.Event, label: "Sửa thông tin" },
  { step: BOOKING_STEP.Menu, label: "Sửa món" },
  { step: BOOKING_STEP.Services, label: "Sửa dịch vụ" },
];

export function OrderReview({
  meals,
  estimates,
  contact,
  onEdit,
}: {
  meals: BookingMeal[];
  estimates: MealEstimate[];
  contact: BookingContact;
  onEdit: (step: BookingStep) => void;
}) {
  return (
    <>
      <section className="card meal-summary">
        <header className="l-between">
          <h3 className="meal-summary-title">Người đặt</h3>
          <Button
            size="sm"
            variant="text"
            onClick={() => onEdit(BOOKING_STEP.Contact)}
          >
            Sửa
          </Button>
        </header>
        <dl className="meal-summary-facts">
          <div>
            <dt>Họ tên</dt>
            <dd>{contact.name.trim() || "Chưa nhập"}</dd>
          </div>
          <div>
            <dt>Điện thoại</dt>
            <dd>{contact.phone.trim() || "Chưa nhập"}</dd>
          </div>
          {contact.note.trim() ? (
            <div>
              <dt>Ghi chú</dt>
              <dd>{contact.note}</dd>
            </div>
          ) : null}
        </dl>
      </section>
      {meals.map((meal, index) => {
        const price = estimates[index].price;
        return (
          <div key={index} className="l-stack gap-2">
            <EstimateMealSummary
              meal={meal}
              index={index}
              aside={
                <div className="l-row gap-4">
                  {MEAL_EDITS.map(({ step, label }) => (
                    <Button
                      key={step}
                      size="sm"
                      variant="text"
                      onClick={() => onEdit(step)}
                    >
                      {label}
                    </Button>
                  ))}
                </div>
              }
            />
            {price ? (
              <div className="card">
                <div className="max-w-105">
                  <MealPriceBreakdown price={price} />
                </div>
              </div>
            ) : null}
          </div>
        );
      })}
    </>
  );
}
