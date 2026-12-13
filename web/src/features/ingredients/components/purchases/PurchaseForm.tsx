"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { newIdempotencyKey } from "@/lib/api/client";
import { ApiError, apiErrorMessage } from "@/lib/api/error";
import {
  createIngredientPurchase,
  updateIngredientPurchase,
} from "@/lib/api/inventory";
import { formatDayMonthYear, formatNumber, toIsoDate } from "@/lib/format";
import { LIVE_VALIDATION_MODE, purchaseHeaderSchema } from "@/lib/validation";

import { formatQuantity } from "../../lib/inventoryMonth";
import type {
  IngredientPurchaseView,
  IngredientView,
} from "../../lib/useInventory";
import {
  parseLine,
  PurchaseLinesTable,
  type DraftLine,
  type IngredientOption,
} from "./PurchaseLinesTable";

const NOTES_MAX_LENGTH = 2000;

/** Spring accepts at most this many lines on one purchase. */
const LINES_MAX = 200;

const purchaseSchema = purchaseHeaderSchema.extend({
  notes: z
    .string()
    .trim()
    .max(NOTES_MAX_LENGTH, `Ghi chú tối đa ${NOTES_MAX_LENGTH} ký tự`),
});

/** Purchases are dated by day; Spring reads the month in Vietnam time. */
const VIETNAM_MIDNIGHT = "T00:00:00+07:00";

export function PurchaseForm({
  formId,
  purchase,
  ingredients,
  onSaved,
}: {
  formId: string;
  /** Null creates a purchase. */
  purchase: IngredientPurchaseView | null;
  /** Active ingredients. */
  ingredients: IngredientView[];
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [idempotencyKey, setIdempotencyKey] = useState(newIdempotencyKey);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [errors, setErrors] = useState<string[]>([]);

  const savedDate = purchase?.enteredAt
    ? formatDayMonthYear(new Date(purchase.enteredAt))
    : "";
  const options: IngredientOption[] = [
    ...ingredients.map((ingredient) => ({
      id: ingredient.id ?? "",
      name: ingredient.name ?? "",
      standardUnit: ingredient.standardUnit ?? "",
      currentPrice: ingredient.currentPrice ?? 0,
    })),
    ...(purchase?.lines ?? [])
      .filter(
        (line) =>
          !ingredients.some((ingredient) => ingredient.id === line.ingredientId)
      )
      .map((line) => ({
        id: line.ingredientId ?? "",
        name: line.ingredientName ?? "",
        standardUnit: line.unitSnapshot ?? "",
        currentPrice: undefined,
      })),
  ];

  const {
    register,
    handleSubmit,
    formState: { errors: headerErrors },
  } = useForm({
    resolver: zodResolver(purchaseSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      date: savedDate,
      supplier: purchase?.supplierName ?? "",
      phone: purchase?.supplierPhone ?? "",
      notes: purchase?.notes ?? "",
    },
  });
  const [lines, setLines] = useState<DraftLine[]>(() =>
    purchase
      ? (purchase.lines ?? []).map((line) => ({
          ingredientId: line.ingredientId ?? "",
          quantity: formatQuantity(line.quantity ?? 0),
          price: formatNumber(line.unitPrice ?? 0),
        }))
      : [
          {
            ingredientId: options[0].id,
            quantity: "",
            price: formatNumber(options[0].currentPrice ?? 0),
          },
        ]
  );

  const save = handleSubmit(async ({ date, supplier, phone, notes }) => {
    setSubmitError(null);
    const parsed = lines.map(parseLine);
    const problems = [
      ...(parsed.some((line) => line.quantity === null || line.quantity <= 0)
        ? ["Mỗi dòng cần lượng lớn hơn 0, tối đa 6 chữ số thập phân."]
        : []),
      ...(parsed.some((line) => line.unitPrice === null)
        ? ["Nhập đơn giá cho mọi dòng."]
        : []),
      ...(new Set(lines.map((line) => line.ingredientId)).size !== lines.length
        ? ["Mỗi nguyên liệu chỉ ghi một dòng."]
        : []),
      ...(lines.length > LINES_MAX
        ? [`Một phiếu tối đa ${LINES_MAX} dòng; tách thành nhiều phiếu.`]
        : []),
    ];
    const isoDate = toIsoDate(date);
    if (!isoDate) problems.push("Ngày nhập không hợp lệ.");
    setErrors(problems);
    if (problems.length > 0 || !isoDate) return;

    const body = {
      enteredAt:
        purchase?.enteredAt && date === savedDate
          ? purchase.enteredAt
          : `${isoDate}${VIETNAM_MIDNIGHT}`,
      supplierName: supplier,
      supplierPhone: phone || undefined,
      notes: notes || undefined,
      lines: parsed.map((line) => ({
        ingredientId: line.ingredientId,
        standardUnit:
          options.find((option) => option.id === line.ingredientId)
            ?.standardUnit ?? "",
        quantity: line.quantity ?? 0,
        unitPrice: line.unitPrice ?? 0,
      })),
    };

    try {
      const saved = purchase
        ? await updateIngredientPurchase(purchase.id ?? "", body)
        : await createIngredientPurchase(idempotencyKey, body);
      showToast(
        purchase
          ? `Đã lưu thay đổi phiếu ${saved.code}`
          : `Đã lưu phiếu ${saved.code} với ${lines.length} dòng`
      );
      onSaved();
    } catch (error) {
      if (!purchase && error instanceof ApiError && error.status < 500) {
        setIdempotencyKey(newIdempotencyKey());
      }
      setSubmitError(apiErrorMessage(error));
    }
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <Alert tone="info">
        Phiếu nhập trong tháng đã nộp kiểm kê sẽ đưa kỳ về nháp để thủ kho kiểm
        kê lại.
      </Alert>
      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Thông tin phiếu</h3>
        <div className="l-grid l-grid-3">
          <TextField
            id="purchase-date"
            label="Ngày nhập"
            placeholder="dd/mm/yyyy"
            {...register("date")}
            error={headerErrors.date?.message}
          />
          <TextField
            id="purchase-supplier"
            label="Nhà cung cấp"
            placeholder="Chợ Bà Chiểu"
            {...register("supplier")}
            error={headerErrors.supplier?.message}
            hint="Mua ở chợ có thể bỏ trống SĐT."
          />
          <TextField
            id="purchase-phone"
            label="SĐT nhà cung cấp"
            type="tel"
            inputMode="tel"
            {...register("phone")}
            error={headerErrors.phone?.message}
          />
        </div>
        <TextField
          id="purchase-notes"
          label="Ghi chú"
          {...register("notes")}
          error={headerErrors.notes?.message}
        />
      </section>
      <PurchaseLinesTable lines={lines} options={options} onChange={setLines} />
      {errors.length > 0 ? (
        <ul className="l-stack gap-0.5" role="alert">
          {errors.map((error) => (
            <li key={error} className="field-error">
              {error}
            </li>
          ))}
        </ul>
      ) : null}
    </form>
  );
}
