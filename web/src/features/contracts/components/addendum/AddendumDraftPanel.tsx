"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { SelectField } from "@/components/ui/SelectField";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { BUSINESS_SETTINGS } from "@/constants/settings";
import {
  ADDENDUM_STATUS,
  CONFIRMATION_METHOD,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import {
  cancelAddendum,
  confirmAddendum,
  createAddendum,
  previewAddendum,
} from "@/lib/backend/actions";
import { dispatch, nowInstant, useSession } from "@/lib/backend/client";
import { daysBetween } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { PaperSignatureForm } from "../issuance/PaperSignatureForm";
import { mealLabel, useContractView } from "../../lib/contractView";

import { BeforeAfterTable } from "./BeforeAfterTable";

const NO_CHANGE = "none";

/** UC-HD-05 for staff: draft, customer confirmation, extra deposit, application. */
export function AddendumDraftPanel({ number }: { number: string }) {
  const showToast = useToast();
  const session = useSession();
  const { state, view } = useContractView(number);
  const [mealId, setMealId] = useState("");
  const [tables, setTables] = useState<number | null>(null);
  const [dishOut, setDishOut] = useState(NO_CHANGE);
  const [dishIn, setDishIn] = useState(NO_CHANGE);
  if (!view) return null;
  const actor = session?.name ?? "Tư vấn";

  const editable =
    view.contract.status === CONTRACT_STATUS.Active
      ? view.meals.filter((meal) => meal.status === MEAL_STATUS.Confirmed)
      : [];
  const meal = editable.find((item) => item.id === mealId) ?? editable[0];
  const open = view.addenda.filter(
    (addendum) =>
      addendum.status === ADDENDUM_STATUS.Pending ||
      addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
  );
  const servingTables = tables ?? meal?.servingTables ?? 0;
  const swap =
    dishOut !== NO_CHANGE && dishIn !== NO_CHANGE
      ? { outDishId: dishOut, inDishId: dishIn }
      : null;
  const preview = meal
    ? previewAddendum(
        state,
        { mealId: meal.id, servingTables, swap },
        nowInstant()
      )
    : null;

  return (
    <>
      <PanelHeader
        title="Sửa hợp đồng bằng phụ lục"
        subtitle={view.contract.number}
      />
      {meal && preview?.addendum ? (
        <div className="l-grid l-grid-2 items-start">
          <section className="card l-stack">
            <SelectField
              id="addendum-meal"
              label="Bữa cần sửa"
              options={editable.map((item) => ({
                value: item.id,
                label: mealLabel(item),
              }))}
              value={meal.id}
              onValueChange={(value) => {
                setMealId(value);
                setTables(null);
                setDishOut(NO_CHANGE);
                setDishIn(NO_CHANGE);
              }}
            />
            <p className="text-small text-soft">
              Còn {daysBetween(nowInstant(), meal.startsAt)} ngày. Đổi món cần
              còn ít nhất {BUSINESS_SETTINGS.dishChangeCutoffDays} ngày, đổi số
              bàn cần còn ít nhất {BUSINESS_SETTINGS.tableChangeCutoffDays}{" "}
              ngày.
            </p>
            <TextField
              id="addendum-tables"
              label="Số bàn ăn mới"
              type="number"
              min={1}
              value={servingTables}
              onChange={(event) =>
                setTables(
                  Math.max(0, Math.floor(Number(event.target.value) || 0))
                )
              }
              hint={`Ký ban đầu ${meal.originalServingTables} bàn, giảm tối đa ${Math.floor(meal.originalServingTables * BUSINESS_SETTINGS.maxTableReductionRate)} bàn.`}
            />
            <div className="l-grid l-grid-2">
              <SelectField
                id="addendum-dish-out"
                label="Đổi món"
                options={[
                  { value: NO_CHANGE, label: "Không đổi" },
                  ...meal.dishes.map((dish) => ({
                    value: dish.dishId,
                    label: dish.name,
                  })),
                ]}
                value={dishOut}
                onValueChange={setDishOut}
              />
              <SelectField
                id="addendum-dish-in"
                label="Thay bằng"
                disabled={dishOut === NO_CHANGE}
                options={[
                  { value: NO_CHANGE, label: "Chọn món" },
                  ...state.dishes
                    .filter(
                      (dish) =>
                        dish.active &&
                        !meal.dishes.some((item) => item.dishId === dish.id)
                    )
                    .map((dish) => ({
                      value: dish.id,
                      label: `${dish.name} · ${formatMoney(dish.price)}`,
                    })),
                ]}
                value={dishIn}
                onValueChange={setDishIn}
              />
            </div>
            {preview.errors.length ? (
              <Alert tone="error">{preview.errors.join(" ")}</Alert>
            ) : null}
            <Button
              variant="primary"
              disabled={preview.errors.length > 0}
              onClick={() => {
                const outcome = dispatch(
                  createAddendum,
                  { mealId: meal.id, servingTables, swap },
                  actor
                );
                showToast(
                  outcome.ok
                    ? "Đã lập phụ lục, chờ khách xác nhận"
                    : outcome.errors[0],
                  outcome.ok ? "success" : "error"
                );
                if (outcome.ok) {
                  setTables(null);
                  setDishOut(NO_CHANGE);
                  setDishIn(NO_CHANGE);
                }
              }}
            >
              Lập phụ lục
            </Button>
          </section>
          <section className="card l-stack">
            <h3 className="card-title card-title-flush">Trước và sau</h3>
            <BeforeAfterTable
              before={preview.addendum.before}
              after={preview.addendum.after}
            />
            <MoneyRow
              label="Chênh lệch"
              value={formatMoney(preview.addendum.difference)}
            />
            <MoneyRow
              label={`Cọc thêm (tăng trên ${BUSINESS_SETTINGS.extraDepositTableThreshold} bàn)`}
              value={formatMoney(preview.addendum.extraDeposit)}
              total
            />
            <p className="text-small text-soft">
              Món không đổi giữ giá đã chốt; món mới tính theo giá hiện hành.
            </p>
          </section>
        </div>
      ) : (
        <EmptyState>
          Chỉ sửa được bữa đã xác nhận của hợp đồng đang hiệu lực.
        </EmptyState>
      )}

      {open.length ? (
        <PanelHeader title="Phụ lục đang chờ" count={open.length} />
      ) : null}
      {open.map((addendum) => {
        const target = view.meals.find((item) => item.id === addendum.mealId);
        return (
          <div key={addendum.id} className="l-grid l-grid-2 items-start">
            <section className="card l-stack">
              <div className="l-between">
                <h3 className="card-title card-title-flush">
                  Phụ lục {addendum.number} · {target ? mealLabel(target) : ""}
                </h3>
                <StatusBadge domain="addendum" status={addendum.status} />
              </div>
              <BeforeAfterTable
                before={addendum.before}
                after={addendum.after}
              />
              <MoneyRow
                label="Chênh lệch"
                value={formatMoney(addendum.difference)}
              />
              <MoneyRow
                label="Cọc thêm"
                value={formatMoney(addendum.extraDeposit)}
                total
              />
              {addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit ? (
                <Alert tone="wait">
                  Khách đã đồng ý. Thu cọc thêm ở tab Thu tiền hoặc qua QR của
                  khách để áp dụng.
                </Alert>
              ) : null}
              <div className="l-row justify-end">
                <Button
                  variant="danger"
                  size="sm"
                  onClick={() => {
                    const outcome = dispatch(
                      cancelAddendum,
                      addendum.id,
                      actor
                    );
                    showToast(
                      outcome.ok
                        ? "Đã hủy phụ lục, bữa giữ nguyên"
                        : outcome.errors[0],
                      outcome.ok ? "info" : "error"
                    );
                  }}
                >
                  Hủy phụ lục
                </Button>
              </div>
            </section>
            {addendum.status === ADDENDUM_STATUS.Pending ? (
              <PaperSignatureForm
                idPrefix={`addendum-${addendum.id}`}
                title="Khách ký phụ lục giấy"
                defaultSigner={view.order?.customerName ?? ""}
                onSubmit={({ signerName, attachments }) => {
                  const outcome = dispatch(
                    confirmAddendum,
                    {
                      addendumId: addendum.id,
                      method: CONFIRMATION_METHOD.Paper,
                      signerName,
                      accountPhone: null,
                      attachments,
                    },
                    actor
                  );
                  showToast(
                    outcome.ok
                      ? "Đã ghi nhận phụ lục đã ký"
                      : outcome.errors[0],
                    outcome.ok ? "success" : "error"
                  );
                  return outcome.ok;
                }}
              />
            ) : null}
          </div>
        );
      })}
    </>
  );
}
