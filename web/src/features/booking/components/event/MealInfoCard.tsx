"use client";

import { Button } from "@/components/ui/Button";
import { EventDatePicker } from "@/components/ui/EventDatePicker";
import { Field } from "@/components/ui/Field";
import { TextField } from "@/components/ui/TextField";
import { TimeSelect } from "@/components/ui/TimeSelect";
import { BUSINESS_SETTINGS } from "@/constants/settings";
import { type BookingMeal } from "@/lib/demoStore";

import { BookingMealCard } from "../flow/BookingMealCard";

const toCount = (text: string) => Math.max(0, Math.floor(Number(text) || 0));

export function MealInfoCard({
  meal,
  index,
  errors,
  removable,
  onChange,
  onRemove,
}: {
  meal: BookingMeal;
  index: number;
  errors: string[];
  removable: boolean;
  onChange: (patch: Partial<BookingMeal>) => void;
  onRemove: () => void;
}) {
  return (
    <BookingMealCard
      meal={meal}
      index={index}
      errors={errors}
      showHeader={false}
    >
      <div className="meal-field-group">
        <div className="l-between">
          <h4>Tên bữa và địa điểm</h4>
          {removable ? (
            <Button size="sm" variant="text" onClick={onRemove}>
              Bỏ bữa này
            </Button>
          ) : null}
        </div>
        <div className="l-grid l-grid-2">
          <TextField
            id={`meal-name-${index}`}
            label="Tên bữa"
            placeholder="Ví dụ: Tiệc cưới nhà gái"
            value={meal.name}
            onChange={(event) => onChange({ name: event.target.value })}
          />
          <TextField
            id={`meal-event-type-${index}`}
            label="Loại tiệc"
            placeholder="Ví dụ: Cưới hỏi, Giỗ, Họp mặt"
            value={meal.eventType}
            onChange={(event) => onChange({ eventType: event.target.value })}
          />
        </div>
        <TextField
          id={`meal-address-${index}`}
          label="Địa chỉ tổ chức"
          hint={`Trong phạm vi ${BUSINESS_SETTINGS.serviceRadiusKm} km.`}
          placeholder="Số nhà, đường, phường/quận"
          autoComplete="street-address"
          value={meal.address}
          onChange={(event) => onChange({ address: event.target.value })}
        />
      </div>

      <div className="meal-field-group">
        <h4>Ngày và giờ</h4>
        <EventDatePicker
          id={`meal-date-${index}`}
          value={meal.date}
          onChange={(date) => onChange({ date })}
        />
        <div className="l-grid l-grid-2 max-w-105">
          <Field id={`meal-start-${index}`} label="Bắt đầu">
            <TimeSelect
              id={`meal-start-${index}`}
              value={meal.startTime}
              onChange={(startTime) => onChange({ startTime })}
            />
          </Field>
          <Field id={`meal-end-${index}`} label="Kết thúc">
            <TimeSelect
              id={`meal-end-${index}`}
              value={meal.endTime}
              onChange={(endTime) => onChange({ endTime })}
            />
          </Field>
        </div>
      </div>

      <div className="meal-field-group">
        <h4>Số bàn</h4>
        <div className="l-grid l-grid-2">
          <TextField
            id={`meal-serving-tables-${index}`}
            label="Số bàn ăn"
            type="number"
            min={BUSINESS_SETTINGS.minimumServingTables}
            inputMode="numeric"
            hint="Mỗi bàn ăn tính cho 10 người."
            value={meal.servingTables}
            onChange={(event) =>
              onChange({ servingTables: toCount(event.target.value) })
            }
          />
          <TextField
            id={`meal-setup-tables-${index}`}
            label="Số bàn bày cùng lúc"
            type="number"
            min={1}
            inputMode="numeric"
            hint="Ít hơn số bàn ăn nếu khách ngồi theo nhiều lượt."
            value={meal.setupTables}
            onChange={(event) =>
              onChange({ setupTables: toCount(event.target.value) })
            }
          />
        </div>
      </div>
    </BookingMealCard>
  );
}
