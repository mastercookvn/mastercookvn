"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { SegmentedControl } from "@/components/ui/SegmentedControl";
import { TextareaField } from "@/components/ui/TextareaField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { num } from "@/components/ui/tableColumns";
import {
  CANCELLATION_REASON,
  MEAL_STATUS,
  type CancellationReason,
} from "@/constants/statuses";
import type { components } from "@/lib/api/schema";
import {
  applyCancellation,
  markNoShow,
  quoteCancellation,
} from "@/lib/remote/contracts";
import { formatMoney } from "@/lib/format";

import { mealLabel, useContractView } from "../../lib/contractView";

type CancellationView = components["schemas"]["CancellationView"];

const CANCELLABLE: readonly string[] = [
  MEAL_STATUS.Planned,
  MEAL_STATUS.Confirmed,
  MEAL_STATUS.Preparing,
];

const REASON_OPTIONS = [
  { value: CANCELLATION_REASON.Request, label: "Khách yêu cầu hủy" },
  { value: CANCELLATION_REASON.NoShow, label: "Khách vắng mặt" },
];

/** UC-HD-06: some or all unserved meals; staff may also record a no-show (BR10). */
export function CancelMealsForm({
  number,
  staff,
}: {
  number: string;
  staff: boolean;
}) {
  const showToast = useToast();
  const { view } = useContractView(number);
  const [selected, setSelected] = useState<string[]>([]);
  const [reason, setReason] = useState<CancellationReason>(
    CANCELLATION_REASON.Request
  );
  const [note, setNote] = useState("");
  const [charge, setCharge] = useState("");
  const [quote, setQuote] = useState<CancellationView | null>(null);
  const [busy, setBusy] = useState(false);

  if (!view) return null;
  const meals = view.meals.filter((meal) => CANCELLABLE.includes(meal.status));
  if (!meals.length) {
    return <EmptyState>Không còn bữa nào có thể hủy.</EmptyState>;
  }

  const noShow = reason === CANCELLATION_REASON.NoShow;
  const chosen = meals.filter((meal) => selected.includes(meal.id));
  const rows = (quote?.meals ?? []).flatMap((item) => {
    const meal = view.meals.find((entry) => entry.id === item.mealId);
    return meal ? [{ meal, item }] : [];
  });

  const select = (ids: string[]) => {
    setSelected(ids);
    setQuote(null);
  };

  const ask = async () => {
    setBusy(true);
    const outcome = await quoteCancellation(
      view.contract.orderId,
      selected,
      note.trim()
    );
    setBusy(false);
    if (outcome.ok) setQuote(outcome.value);
    else showToast(outcome.errors[0], "error");
  };

  const confirm = async () => {
    if (!quote?.id) return;
    const outcome = await applyCancellation(quote.id);
    showToast(
      outcome.ok
        ? `Đã hủy ${selected.length} bữa. Số tiền được hoàn: ${formatMoney(quote.totalRefund ?? 0)}.`
        : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
    setQuote(null);
    if (outcome.ok) setSelected([]);
  };

  const recordAbsence = async () => {
    setBusy(true);
    for (const meal of chosen) {
      const outcome = await markNoShow(meal.id, {
        reason: note.trim(),
        agreedAdditionalCharge: Number(charge.replace(/\D/g, "")) || 0,
        agreementNotes: note.trim(),
      });
      if (!outcome.ok) {
        showToast(outcome.errors[0], "error");
        setBusy(false);
        return;
      }
    }
    setBusy(false);
    setSelected([]);
    showToast(`Đã ghi khách vắng mặt cho ${chosen.length} bữa.`);
  };

  return (
    <div className="l-grid l-grid-2 items-start">
      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Chọn bữa cần hủy</h3>
        {meals.map((meal) => (
          <CheckboxLabel
            key={meal.id}
            checked={selected.includes(meal.id)}
            onChange={(event) =>
              select(
                event.target.checked
                  ? [...selected, meal.id]
                  : selected.filter((id) => id !== meal.id)
              )
            }
          >
            {mealLabel(meal)} · {formatMoney(meal.price.total)}
          </CheckboxLabel>
        ))}
        {meals.length > 1 ? (
          <Button
            size="sm"
            variant="text"
            className="self-start"
            onClick={() => select(meals.map((meal) => meal.id))}
          >
            Chọn tất cả bữa còn lại
          </Button>
        ) : null}
        {staff ? (
          <SegmentedControl
            label="Trường hợp"
            options={REASON_OPTIONS}
            value={reason}
            onChange={(value) => {
              setReason(value as CancellationReason);
              setQuote(null);
            }}
          />
        ) : null}
        {noShow ? (
          <TextField
            id="cancel-charge"
            label="Phí phát sinh đã thỏa thuận (đ)"
            inputMode="numeric"
            value={charge}
            onChange={(event) => setCharge(event.target.value)}
          />
        ) : null}
        <TextareaField
          id="cancel-note"
          label="Lý do (bắt buộc)"
          value={note}
          onChange={(event) => {
            setNote(event.target.value);
            setQuote(null);
          }}
        />
      </section>

      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Nếu hủy</h3>
        {rows.length ? (
          <DataTable
            searchable={false}
            columns={[
              "Bữa",
              num("Tiền cọc của bữa"),
              num("Được hoàn"),
              num("Không hoàn"),
            ]}
            rows={rows.map(({ meal, item }) => [
              mealLabel(meal),
              formatMoney(item.refundBasisDeposit ?? 0),
              formatMoney(item.refundAmount ?? 0),
              formatMoney(item.retainedAmount ?? 0),
            ])}
          />
        ) : (
          <p className="text-soft text-small">
            {noShow
              ? "Khách vắng mặt được ghi theo từng bữa đã chọn."
              : "Chọn bữa, nhập lý do rồi tính số tiền hoàn."}
          </p>
        )}
        {quote ? (
          <Alert tone="info">
            Được hoàn {formatMoney(quote.totalRefund ?? 0)}, không được hoàn{" "}
            {formatMoney(quote.totalRetained ?? 0)}.
          </Alert>
        ) : null}
        <Alert tone="wait">
          Đã hủy thì không khôi phục được. Tiền hoàn được chuyển sau.
        </Alert>
        {noShow ? (
          <Button
            variant="danger"
            disabled={busy || !chosen.length || !note.trim()}
            onClick={recordAbsence}
          >
            Ghi khách vắng mặt
          </Button>
        ) : quote ? (
          <Button variant="danger" onClick={confirm}>
            Xác nhận hủy {selected.length} bữa
          </Button>
        ) : (
          <Button
            variant="primary"
            disabled={busy || !chosen.length || !note.trim()}
            onClick={ask}
          >
            Tính số tiền hoàn
          </Button>
        )}
      </section>
    </div>
  );
}
