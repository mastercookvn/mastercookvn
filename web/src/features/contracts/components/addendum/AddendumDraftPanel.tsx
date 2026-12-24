"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { CountField } from "@/components/ui/CountInput";
import { useCallback, useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { SelectField } from "@/components/ui/SelectField";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { TextareaField } from "@/components/ui/TextareaField";
import { useToast } from "@/components/ui/Toast";
import { BUSINESS_RULES } from "@/constants/settings";
import {
  ADDENDUM_STATUS,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { nowInstant } from "@/lib/backend/client";
import { previewAddendum } from "@/lib/api/contracts";
import { apiErrorMessage } from "@/lib/api/error";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";
import {
  type AddendumDraft,
  draftAddendum,
  dropAddendum,
  signAddendum,
} from "@/lib/remote/contracts";
import { daysBetween } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { PaperSignatureForm } from "../issuance/PaperSignatureForm";
import { mealLabel, useContractView } from "../../lib/contractView";

import { BeforeAfterTable } from "./BeforeAfterTable";

const NO_CHANGE = "none";

/** `request` is the serialized draft, so the preview reloads only when it changes. */
function useAddendumPreview(request: string | null) {
  const load = useCallback(() => {
    if (!request) return Promise.resolve(null);
    const draft = JSON.parse(request) as {
      mealId: string;
      input: AddendumDraft;
    };
    return previewAddendum(draft.mealId, draft.input);
  }, [request]);
  return useApiResource(load).state;
}

/** UC-HD-05 for staff: draft, customer confirmation, extra deposit, application. */
export function AddendumDraftPanel({ number }: { number: string }) {
  const showToast = useToast();
  const { state, view } = useContractView(number);
  const [mealId, setMealId] = useState("");
  const [tables, setTables] = useState<number | null>(null);
  const [dishOut, setDishOut] = useState(NO_CHANGE);
  const [dishIn, setDishIn] = useState(NO_CHANGE);
  const [reason, setReason] = useState("");
  const settings = view?.terms;
  const editable =
    view?.contract.status === CONTRACT_STATUS.Active
      ? view.meals.filter((meal) => meal.status === MEAL_STATUS.Confirmed)
      : [];
  const meal = editable.find((item) => item.id === mealId) ?? editable[0];
  const servingTables = tables ?? meal?.servingTables ?? 0;
  const replacement =
    dishOut !== NO_CHANGE && dishIn !== NO_CHANGE
      ? state.dishes.find((dish) => dish.id === dishIn)
      : undefined;
  const input = {
    servingTables:
      meal && servingTables !== meal.servingTables ? servingTables : undefined,
    dishReplacements: replacement
      ? [
          {
            originalDishId: dishOut,
            replacementDishId: replacement.id,
            agreedStandardPrice: replacement.price,
          },
        ]
      : [],
    reason: reason.trim(),
  };
  const changed =
    input.servingTables !== undefined || input.dishReplacements.length > 0;
  const request =
    meal && changed && input.reason
      ? JSON.stringify({ mealId: meal.id, input })
      : null;
  const previewState = useAddendumPreview(request);
  const open =
    view?.addenda.filter(
      (addendum) =>
        addendum.status === ADDENDUM_STATUS.Pending ||
        addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
    ) ?? [];
  const openPages = usePagination(open, PAGE_SIZE.MealCards);
  if (!view || !settings) return null;
  const preview =
    previewState.status === RESOURCE_STATUS.Ready ? previewState.data : null;
  const previewError =
    previewState.status === RESOURCE_STATUS.Failed
      ? apiErrorMessage(previewState.error)
      : null;
  const side = (content: NonNullable<typeof preview>["before"]) => ({
    servingTables: content?.servingTables ?? 0,
    dishes: (content?.dishes ?? []).map((dish) => ({
      dishId: dish.dishId ?? "",
      name: dish.dishNameSnapshot ?? "",
      unitPrice: dish.standardUnitPriceSnapshot ?? 0,
    })),
    total: content?.price?.total ?? 0,
  });

  return (
    <>
      {meal ? (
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
              còn ít nhất {settings.dishChangeDeadlineDays} ngày, đổi số bàn cần
              còn ít nhất {settings.tableChangeDeadlineDays} ngày.
            </p>
            <CountField
              id="addendum-tables"
              label="Số bàn ăn mới"
              value={servingTables}
              onValueChange={setTables}
              hint={`Ký ban đầu ${meal.originalServingTables} bàn, giảm tối đa ${Math.floor(meal.originalServingTables * settings.maximumTableReductionRate)} bàn.`}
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
            <TextareaField
              id="addendum-reason"
              label="Lý do sửa (bắt buộc)"
              value={reason}
              onChange={(event) => setReason(event.target.value)}
            />
            {previewError ? <Alert tone="error">{previewError}</Alert> : null}
            <Button
              variant="primary"
              disabled={!preview}
              onClick={async () => {
                const outcome = await draftAddendum(meal.id, input);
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
                  setReason("");
                }
              }}
            >
              Lập phụ lục
            </Button>
          </section>
          <section className="card l-stack">
            <h3 className="card-title card-title-flush">Trước và sau</h3>
            {preview ? (
              <>
                <BeforeAfterTable
                  before={side(preview.before)}
                  after={side(preview.after)}
                />
                <MoneyRow
                  label="Chênh lệch"
                  value={formatMoney(preview.difference ?? 0)}
                />
                <MoneyRow
                  label={`Cọc thêm (tăng trên ${BUSINESS_RULES.extraDepositTableThreshold} bàn)`}
                  value={formatMoney(preview.extraDeposit ?? 0)}
                  total
                />
                <p className="text-small text-soft">
                  Món không đổi giữ giá đã chốt; món mới tính theo giá hiện
                  hành.
                </p>
              </>
            ) : (
              <p className="text-small text-soft">
                Đổi số bàn hoặc món và nhập lý do để xem giá mới.
              </p>
            )}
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
      <div className="page-stack">
        {openPages.pageItems.map((addendum) => {
          const target = view.meals.find((item) => item.id === addendum.mealId);
          return (
            <div key={addendum.id} className="l-grid l-grid-2 items-start">
              <section className="card l-stack">
                <div className="l-between">
                  <h3 className="card-title card-title-flush">
                    Phụ lục {addendum.number} ·{" "}
                    {target ? mealLabel(target) : ""}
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
                    onClick={async () => {
                      const outcome = await dropAddendum(addendum.id);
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
                  onSubmit={async ({ signerName, attachments }) => {
                    const outcome = await signAddendum(
                      addendum.id,
                      signerName,
                      attachments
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
      </div>
      <Pagination {...openPages.pagination} label="Phân trang phụ lục" />
    </>
  );
}
