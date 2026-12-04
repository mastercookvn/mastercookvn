"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { MoneyRow } from "@/components/ui/MoneyRow";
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
import { saveSurvey } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import {
  addHours,
  deliveryFeeFor,
  formatInstant,
  suggestedStaff,
  toInstant,
} from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";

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
    surcharge: String(meal.surcharge),
    surchargeReason: meal.surchargeReason,
  };
}

function SurveyForMeal({ order }: { order: WorkspaceOrder }) {
  const showToast = useToast();
  const session = useSession();
  const settings = useBusinessSettings();
  const [mealIndex, setMealIndex] = useState(0);
  const meal = order.mealDetails[mealIndex];
  const [drafts, setDrafts] = useState<Record<string, Draft>>({});
  const draft = drafts[meal.id] ?? draftOf(meal, settings);
  const editable = order.status === ORDER_STATUS.Pending;
  const nextIndex = (mealIndex + 1) % order.mealDetails.length;
  const km = draft.distanceKm === "" ? null : Number(draft.distanceKm);

  const update = (patch: Partial<Draft>) =>
    setDrafts({ ...drafts, [meal.id]: { ...draft, ...patch } });

  const save = () => {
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
    const outcome = dispatch(
      saveSurvey,
      {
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
        surcharge: Math.max(0, Math.round(Number(draft.surcharge) || 0)),
        surchargeReason: draft.surchargeReason,
      },
      session?.name ?? "Tư vấn"
    );
    showToast(
      outcome.ok ? `Đã lưu khảo sát bữa ${mealIndex + 1}` : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
  };

  return (
    <section className="card l-stack">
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
      <div className="l-between">
        <h3 className="card-title card-title-flush">
          Bữa {mealIndex + 1}: {meal.address}
        </h3>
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
      </div>
      {editable ? null : (
        <Alert tone="info">Đơn đã xử lý, khảo sát chỉ để xem.</Alert>
      )}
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

      <div className="l-grid l-grid-3">
        <TextField
          id="survey-km"
          label="Khoảng cách (km)"
          type="number"
          step={0.5}
          min={0}
          disabled={!editable}
          hint={`Tra thủ công. Tham khảo bán kính ${settings.referenceRadiusKm} km.`}
          value={draft.distanceKm}
          onChange={(event) => update({ distanceKm: event.target.value })}
        />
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
          label="Dụng cụ đến (gồm vệ sinh)"
          disabled={!editable}
          hint={`Đã cộng ${settings.equipmentCleaningBufferHours} giờ vệ sinh sau thu hồi.`}
          value={draft.equipmentEndsAt}
          onChange={(event) => update({ equipmentEndsAt: event.target.value })}
        />
      </div>

      <div className="l-grid l-grid-4">
        {STAFF_POSITIONS.map((position) => (
          <TextField
            key={position}
            id={`survey-staff-${position}`}
            label={`${STAFF_POSITION_LABEL[position]} dự kiến`}
            type="number"
            min={0}
            disabled={!editable}
            value={draft.staff[position]}
            onChange={(event) =>
              update({
                staff: {
                  ...draft.staff,
                  [position]: Math.max(
                    0,
                    Math.floor(Number(event.target.value) || 0)
                  ),
                },
              })
            }
          />
        ))}
      </div>

      <div className="l-grid l-grid-2">
        <TextField
          id="survey-surcharge"
          label="Phụ thu thỏa thuận (đ)"
          type="number"
          min={0}
          disabled={!editable}
          value={draft.surcharge}
          onChange={(event) => update({ surcharge: event.target.value })}
        />
        <TextField
          id="survey-surcharge-reason"
          label="Lý do phụ thu"
          disabled={!editable}
          value={draft.surchargeReason}
          onChange={(event) => update({ surchargeReason: event.target.value })}
        />
      </div>

      <div className="max-w-105">
        <MoneyRow
          label="Phí vận chuyển"
          value={formatMoney(
            deliveryFeeFor(
              km === null || Number.isNaN(km) ? null : km,
              settings
            )
          )}
        />
      </div>

      {editable ? (
        <div className="l-row justify-end">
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
