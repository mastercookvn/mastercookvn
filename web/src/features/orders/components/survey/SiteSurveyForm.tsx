"use client";

import { CountField } from "@/components/ui/CountInput";
import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { SegmentedControl } from "@/components/ui/SegmentedControl";
import { TextareaField } from "@/components/ui/TextareaField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { SURVEY_QUESTIONS } from "@/constants/orders";
import type { BusinessSettings } from "@/constants/settings";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import {
  STAFF_POSITION_LABEL,
  STAFF_POSITIONS,
  type StaffPosition,
} from "@/constants/staffing";
import { ORDER_STATUS } from "@/constants/statuses";
import { saveSurvey } from "@/lib/remote/orders";
import {
  addHours,
  deliveryFeeFor,
  formatInstant,
  suggestedStaff,
  toInstant,
} from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";
import { formatAmountText, formatMoney, formatNumber } from "@/lib/format";
import { parseAmountText } from "@/lib/validation";

import {
  useWorkspaceOrder,
  type WorkspaceOrder,
} from "@/features/orders/lib/useOrders";

const toInstantText = (text: string) => {
  const [date, time] = text.trim().split(/\s+/);
  return date && time ? toInstant(date, time) : null;
};

type Draft = {
  answers: string[];
  notes: string;
  distanceKm: string;
  equipmentStartsAt: string;
  equipmentEndsAt: string;
  staff: Record<StaffPosition, number>;
  surcharge: string;
  surchargeReason: string;
};

function draftOf(meal: Meal, settings: BusinessSettings): Draft {
  return {
    answers: SURVEY_QUESTIONS.map(
      (question) =>
        meal.survey?.answers.find((item) => item.question === question)
          ?.answer ?? ""
    ),
    notes: meal.survey?.notes ?? "",
    distanceKm: meal.survey ? String(meal.survey.distanceKm) : "",
    equipmentStartsAt: formatInstant(
      meal.equipmentStartsAt ??
        addHours(meal.startsAt, -settings.staffArrivalBeforeHours)
    ),
    equipmentEndsAt: formatInstant(
      meal.equipmentEndsAt ??
        addHours(meal.endsAt, settings.equipmentCleaningBufferHours)
    ),
    staff: {
      ...suggestedStaff(meal, settings),
      ...meal.plannedStaffByPosition,
    },
    surcharge: meal.surcharge ? formatNumber(meal.surcharge) : "",
    surchargeReason: meal.surchargeReason,
  };
}

function SurveyForMeal({ order }: { order: WorkspaceOrder }) {
  const showToast = useToast();
  const settings = useBusinessSettings();
  const [mealIndex, setMealIndex] = useState(0);
  const meal = order.mealDetails[mealIndex];
  const [drafts, setDrafts] = useState<Record<string, Draft>>({});
  const draft = drafts[meal.id] ?? draftOf(meal, settings);
  const editable = order.status === ORDER_STATUS.Pending;
  const nextIndex = (mealIndex + 1) % order.mealDetails.length;
  const km = draft.distanceKm === "" ? null : Number(draft.distanceKm);
  const deliveryFee = deliveryFeeFor(
    km === null || Number.isNaN(km) ? null : km,
    settings
  );

  const update = (patch: Partial<Draft>) =>
    setDrafts({ ...drafts, [meal.id]: { ...draft, ...patch } });

  const save = async () => {
    const equipmentStartsAt = toInstantText(draft.equipmentStartsAt);
    const equipmentEndsAt = toInstantText(draft.equipmentEndsAt);
    if (km === null || Number.isNaN(km)) {
      showToast("Nhập khoảng cách (km)", "error");
      return;
    }
    if (!equipmentStartsAt || !equipmentEndsAt) {
      showToast("Khung dụng cụ theo dạng dd/MM/yyyy HH:mm", "error");
      return;
    }
    const outcome = await saveSurvey({
      mealId: meal.id,
      distanceKm: km,
      answers: SURVEY_QUESTIONS.map((question, index) => ({
        question,
        answer: draft.answers[index].trim(),
      })),
      notes: draft.notes,
      equipmentStartsAt,
      equipmentEndsAt,
      plannedStaffByPosition: draft.staff,
      surcharge: parseAmountText(draft.surcharge),
      surchargeReason: draft.surchargeReason,
    });
    showToast(
      outcome.ok ? `Đã lưu khảo sát bữa ${mealIndex + 1}` : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
  };

  return (
    <section className="card l-stack">
      <div className="l-between">
        <h3 className="card-title card-title-flush">
          Bữa {mealIndex + 1}: {meal.name || meal.eventType}
          <small className="survey-address">{meal.address}</small>
        </h3>
        <div className="l-row gap-2">
          {order.mealDetails.length > 1 && editable ? (
            <Button
              size="sm"
              onClick={() => {
                const target = order.mealDetails[nextIndex];
                setDrafts({
                  ...drafts,
                  [target.id]: {
                    ...(drafts[target.id] ?? draftOf(target, settings)),
                    answers: draft.answers,
                    notes: draft.notes,
                  },
                });
                showToast(
                  `Đã chép câu trả lời sang bữa ${nextIndex + 1}, nhớ lưu bữa đó`
                );
              }}
            >
              Chép sang bữa {nextIndex + 1}
            </Button>
          ) : null}
          {order.mealDetails.length > 1 ? (
            <SegmentedControl
              label="Bữa đang khảo sát"
              options={order.mealDetails.map((item, index) => ({
                value: String(index),
                label: `Bữa ${index + 1}${item.survey ? " ✓" : ""}`,
              }))}
              value={String(mealIndex)}
              onChange={(value) => setMealIndex(Number(value))}
            />
          ) : null}
        </div>
      </div>
      {editable ? null : (
        <Alert tone="info">Đơn đã xử lý, khảo sát chỉ để xem.</Alert>
      )}
      <fieldset className="form-section">
        <legend>Hiện trạng địa điểm</legend>
        <div className="l-grid l-grid-3">
          {SURVEY_QUESTIONS.map((question, index) => (
            <TextField
              key={`${meal.id}-${question}`}
              id={`survey-${index}`}
              label={question}
              disabled={!editable}
              value={draft.answers[index]}
              onChange={(event) =>
                update({
                  answers: draft.answers.map((answer, i) =>
                    i === index ? event.target.value : answer
                  ),
                })
              }
            />
          ))}
        </div>
        <TextareaField
          id="survey-note"
          label="Ghi chú hiện trạng"
          disabled={!editable}
          value={draft.notes}
          onChange={(event) => update({ notes: event.target.value })}
        />
      </fieldset>
      <fieldset className="form-section">
        <legend>Vận chuyển và dụng cụ</legend>
        <div className="l-grid l-grid-4">
          <TextField
            id="survey-km"
            label="Khoảng cách (km)"
            type="number"
            step={0.5}
            min={0}
            disabled={!editable}
            hint={`Bán kính tham khảo ${settings.referenceRadiusKm} km.`}
            value={draft.distanceKm}
            onChange={(event) => update({ distanceKm: event.target.value })}
          />
          <div className="field">
            <span className="field-legend">Phí vận chuyển</span>
            <output className="survey-fee" htmlFor="survey-km">
              {formatMoney(deliveryFee)}
            </output>
          </div>
          <TextField
            id="survey-tool-from"
            label="Dụng cụ từ"
            disabled={!editable}
            hint="dd/MM/yyyy HH:mm"
            value={draft.equipmentStartsAt}
            onChange={(event) =>
              update({ equipmentStartsAt: event.target.value })
            }
          />
          <TextField
            id="survey-tool-to"
            label="Dụng cụ đến"
            disabled={!editable}
            hint={`Gồm ${settings.equipmentCleaningBufferHours} giờ vệ sinh.`}
            value={draft.equipmentEndsAt}
            onChange={(event) =>
              update({ equipmentEndsAt: event.target.value })
            }
          />
        </div>
      </fieldset>
      <fieldset className="form-section">
        <legend>Nhân sự dự kiến</legend>
        <div className="l-grid l-grid-4">
          {STAFF_POSITIONS.map((position) => (
            <CountField
              key={position}
              id={`survey-staff-${position}`}
              label={STAFF_POSITION_LABEL[position]}
              disabled={!editable}
              value={draft.staff[position]}
              onValueChange={(count) =>
                update({ staff: { ...draft.staff, [position]: count } })
              }
            />
          ))}
        </div>
      </fieldset>
      <fieldset className="form-section">
        <legend>Phụ thu thỏa thuận (nếu có)</legend>
        <div className="l-grid l-grid-2">
          <TextField
            id="survey-surcharge"
            label="Số tiền (đ)"
            inputMode="numeric"
            placeholder="0"
            disabled={!editable}
            value={draft.surcharge}
            onChange={(event) =>
              update({ surcharge: formatAmountText(event.target.value) })
            }
          />
          <TextField
            id="survey-surcharge-reason"
            label="Lý do"
            disabled={!editable}
            value={draft.surchargeReason}
            onChange={(event) =>
              update({ surchargeReason: event.target.value })
            }
          />
        </div>
      </fieldset>
      {editable ? (
        <div className="form-savebar">
          <p className="text-small text-soft">
            {meal.survey ? "Bữa này đã khảo sát." : "Bữa này chưa khảo sát."}
          </p>
          <Button variant="primary" onClick={save}>
            Lưu khảo sát
          </Button>
        </div>
      ) : null}
    </section>
  );
}

export function SiteSurveyForm({ code }: { code: string }) {
  const order = useWorkspaceOrder(code);
  return order && order.mealDetails.length ? (
    <SurveyForMeal key={order.code} order={order} />
  ) : null;
}
