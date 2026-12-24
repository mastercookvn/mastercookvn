"use client";

import { ClipboardIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { AddressField } from "@/components/ui/AddressField";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { EventDatePicker } from "@/components/ui/EventDatePicker";
import { Field, fieldMessageId } from "@/components/ui/Field";
import { TextField } from "@/components/ui/TextField";
import { TimeInput } from "@/components/ui/TimeInput";
import { NO_TABLE_SERVICE_LABEL } from "@/constants/booking";
import { BUSINESS_RULES } from "@/constants/settings";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { type BookingMeal } from "@/lib/demoStore";
import { formatDuration } from "@/lib/format";

import type { MealInfoField } from "@/features/booking/lib/estimate";

import { BookingMealCard } from "../flow/BookingMealCard";
import { normalizeCountInput } from "../../lib/count";

export function MealInfoCard({
  meal,
  index,
  errors,
  removable,
  onChange,
  onCopyPrevious,
  onRemove,
}: {
  meal: BookingMeal;
  index: number;
  errors: Partial<Record<MealInfoField, string>>;
  removable: boolean;
  onChange: (patch: Partial<BookingMeal>) => void;
  /** Staff fill a meal from the one before; customers add meals already filled. */
  onCopyPrevious?: () => void;
  onRemove: () => void;
}) {
  const settings = useBusinessSettings();
  const withoutTableService = meal.setupTables === 0;
  const duration = formatDuration(meal.startTime, meal.endTime);
  return (
    <BookingMealCard
      meal={meal}
      index={index}
      showHeader={removable}
      aside={
        <div className="l-row gap-4">
          {onCopyPrevious ? (
            <Button size="sm" variant="text" onClick={onCopyPrevious}>
              <ClipboardIcon size={16} />
              Điền giống bữa {index}
            </Button>
          ) : null}
          <Button size="sm" variant="text" onClick={onRemove}>
            Bỏ bữa này
          </Button>
        </div>
      }
    >
      <div className="meal-field-group">
        <h4>Tên bữa và địa điểm</h4>
        <div className="l-grid l-grid-2">
          <TextField
            id={`meal-event-type-${index}`}
            label="Loại tiệc"
            placeholder="Ví dụ: Cưới hỏi, Giỗ, Họp mặt"
            value={meal.eventType}
            error={errors.eventType}
            onChange={(event) => onChange({ eventType: event.target.value })}
          />
          <TextField
            id={`meal-name-${index}`}
            label="Tên bữa (không bắt buộc)"
            placeholder="Ví dụ: Tiệc cưới nhà gái"
            value={meal.name}
            onChange={(event) => onChange({ name: event.target.value })}
          />
        </div>
        <AddressField
          id={`meal-address-${index}`}
          label="Địa chỉ tổ chức"
          hint={`Trong phạm vi ${settings.referenceRadiusKm} km. Miễn phí vận chuyển ${settings.freeDeliveryRadiusKm} km đầu.`}
          placeholder="Số nhà, đường, phường/quận"
          value={meal.address}
          error={errors.address}
          onChange={(address) => onChange({ address })}
        />
      </div>

      <div className="meal-field-group">
        <h4>Ngày và giờ</h4>
        <div className="meal-datetime-row">
          <Field
            id={`meal-date-${index}`}
            label="Ngày tổ chức"
            error={errors.date}
          >
            <EventDatePicker
              id={`meal-date-${index}`}
              value={meal.date}
              window={{
                fromDays: settings.minimumAdvanceBookingDays,
                toDays: settings.maximumAdvanceBookingDays,
              }}
              invalid={Boolean(errors.date)}
              describedBy={
                errors.date ? fieldMessageId(`meal-date-${index}`) : undefined
              }
              onChange={(date) => onChange({ date })}
            />
          </Field>
          <Field
            id={`meal-start-${index}`}
            label="Bắt đầu"
            error={errors.startTime}
          >
            <TimeInput
              id={`meal-start-${index}`}
              value={meal.startTime}
              invalid={Boolean(errors.startTime)}
              describedBy={
                errors.startTime
                  ? fieldMessageId(`meal-start-${index}`)
                  : undefined
              }
              onChange={(startTime) => onChange({ startTime })}
            />
          </Field>
          <Field
            id={`meal-end-${index}`}
            label="Kết thúc"
            error={errors.endTime}
          >
            <TimeInput
              id={`meal-end-${index}`}
              value={meal.endTime}
              invalid={Boolean(errors.endTime)}
              describedBy={
                errors.endTime ? fieldMessageId(`meal-end-${index}`) : undefined
              }
              onChange={(endTime) => onChange({ endTime })}
            />
          </Field>
        </div>
        <p className="meal-time-hint" aria-live="polite">
          {duration ? (
            <>
              Tiệc kéo dài <b>{duration}</b>. Gõ số liền như 1730, hoặc dùng
              phím mũi tên để chỉnh 15 phút.
            </>
          ) : (
            "Gõ số liền như 1730, hệ thống tự thành 17:30."
          )}
        </p>
      </div>

      <div className="meal-field-group">
        <h4>Số bàn</h4>
        <div className="l-grid l-grid-2">
          <TextField
            id={`meal-serving-tables-${index}`}
            label="Số bàn ăn"
            type="number"
            min={settings.minimumServingTables}
            inputMode="numeric"
            hint={`Mỗi bàn ăn tính cho ${BUSINESS_RULES.guestsPerStandardTable} người.`}
            value={meal.servingTables}
            error={errors.servingTables}
            onFocus={(event) => event.currentTarget.select()}
            onChange={(event) => {
              const servingTables = normalizeCountInput(event.target.value);
              onChange(
                withoutTableService
                  ? { servingTables }
                  : {
                      servingTables,
                      setupTables: Math.min(meal.setupTables, servingTables),
                    }
              );
            }}
          />
          {withoutTableService ? null : (
            <TextField
              id={`meal-setup-tables-${index}`}
              label="Số bàn bày cùng lúc"
              type="number"
              min={1}
              max={meal.servingTables}
              inputMode="numeric"
              hint="Ít hơn số bàn ăn nếu khách ngồi theo nhiều lượt."
              value={meal.setupTables}
              error={errors.setupTables}
              onFocus={(event) => event.currentTarget.select()}
              onChange={(event) =>
                onChange({
                  setupTables: normalizeCountInput(event.target.value),
                })
              }
            />
          )}
        </div>
        <CheckboxLabel
          checked={withoutTableService}
          onChange={(event) =>
            onChange({
              setupTables: event.target.checked ? 0 : meal.servingTables,
            })
          }
        >
          {NO_TABLE_SERVICE_LABEL}
        </CheckboxLabel>
        <p className="text-small text-soft">
          {withoutTableService
            ? "Phù hợp tiệc nhỏ một, hai bàn: chúng tôi nấu và mang món cùng chén đĩa đến, bạn tự bày bàn. Không mang bàn ghế và không có người phục vụ tại tiệc."
            : "Tiệc nhỏ một, hai bàn có thể chọn không cần bày bàn và phục vụ để chỉ nhận món."}
        </p>
      </div>
    </BookingMealCard>
  );
}
