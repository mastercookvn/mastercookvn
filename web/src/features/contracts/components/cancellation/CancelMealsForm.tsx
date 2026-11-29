"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { DataTable } from "@/components/ui/DataTable";
import { Dialog } from "@/components/ui/Dialog";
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
import { cancelMeals, previewCancellation } from "@/lib/backend/actions";
import { dispatch, nowInstant, useSession } from "@/lib/backend/client";
import { formatInstant, toInstant } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { mealLabel, useContractView } from "../../lib/contractView";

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
  const session = useSession();
  const { state, view } = useContractView(number);
  const [selected, setSelected] = useState<string[]>([]);
  const [reason, setReason] = useState<CancellationReason>(
    CANCELLATION_REASON.Request
  );
  const [requestedText, setRequestedText] = useState(() =>
    formatInstant(nowInstant())
  );
  const [note, setNote] = useState("");
  const [confirmOpen, setConfirmOpen] = useState(false);

  if (!view) return null;
  const meals = view.meals.filter((meal) => CANCELLABLE.includes(meal.status));
  if (!meals.length) {
    return <EmptyState>Không còn bữa nào có thể hủy.</EmptyState>;
  }

  const [date, time] = requestedText.trim().split(/\s+/);
  const requestedAt = staff
    ? date && time
      ? toInstant(date, time)
      : null
    : nowInstant();
  const chosen = meals.filter((meal) => selected.includes(meal.id));
  const previews = requestedAt
    ? chosen.map((meal) => ({
        meal,
        ...previewCancellation(state, meal, requestedAt, reason),
      }))
    : [];
  const refund = previews.reduce((sum, item) => sum + item.refund, 0);
  const retained = previews.reduce((sum, item) => sum + item.retained, 0);

  const confirm = () => {
    if (!requestedAt) return;
    const outcome = dispatch(
      cancelMeals,
      { mealIds: selected, requestedAt, reason, note },
      session?.name ?? "Khách hàng"
    );
    showToast(
      outcome.ok
        ? `Đã hủy ${selected.length} bữa. Số tiền được hoàn: ${formatMoney(refund)}.`
        : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
    if (outcome.ok) setSelected([]);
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
              setSelected(
                event.target.checked
                  ? [...selected, meal.id]
                  : selected.filter((id) => id !== meal.id)
              )
            }
          >
            {mealLabel(meal)} · {formatMoney(meal.price.total)}
          </CheckboxLabel>
        ))}
        <Button
          size="sm"
          variant="text"
          onClick={() => setSelected(meals.map((meal) => meal.id))}
        >
          Chọn tất cả bữa còn lại
        </Button>
        {staff ? (
          <>
            <SegmentedControl
              label="Trường hợp"
              options={REASON_OPTIONS}
              value={reason}
              onChange={(value) => setReason(value as CancellationReason)}
            />
            <TextField
              id="cancel-requested-at"
              label="Thời điểm khách yêu cầu"
              hint="dd/MM/yyyy HH:mm. Mức hoàn tính theo thời điểm này, không theo lúc xử lý."
              value={requestedText}
              error={requestedAt ? null : "Nhập theo dạng dd/MM/yyyy HH:mm"}
              onChange={(event) => setRequestedText(event.target.value)}
            />
          </>
        ) : null}
        <TextareaField
          id="cancel-note"
          label="Lý do"
          value={note}
          onChange={(event) => setNote(event.target.value)}
        />
      </section>

      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Nếu hủy</h3>
        {previews.length ? (
          <DataTable
            searchable={false}
            columns={[
              "Bữa",
              num("Đã trả"),
              num("Tiền cọc của bữa"),
              num("Được hoàn"),
            ]}
            rows={previews.map((item) => [
              mealLabel(item.meal),
              formatMoney(item.paid),
              formatMoney(item.basis),
              formatMoney(item.refund),
            ])}
          />
        ) : (
          <p className="text-soft text-small">Chọn bữa để xem số tiền hoàn.</p>
        )}
        {previews.length ? (
          <Alert tone="info">
            Được hoàn {formatMoney(refund)}, không được hoàn{" "}
            {formatMoney(retained)}. Tiền trả thêm ngoài tiền cọc luôn được hoàn
            đủ.
          </Alert>
        ) : null}
        <Alert tone="wait">
          Đã hủy thì không khôi phục được. Tiền hoàn được chuyển sau.
        </Alert>
        <Button
          variant="danger"
          disabled={!previews.length}
          onClick={() => setConfirmOpen(true)}
        >
          Hủy {selected.length || ""} bữa
        </Button>
      </section>

      <Dialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title={`Xác nhận hủy ${selected.length} bữa`}
        confirmLabel="Hủy bữa"
        confirmVariant="danger"
        onConfirm={confirm}
      >
        <p className="text-soft">
          Được hoàn {formatMoney(refund)}. Số tiền không được hoàn:{" "}
          {formatMoney(retained)}.
        </p>
      </Dialog>
    </div>
  );
}
