"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { CloseIcon, PlusIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { Select } from "@/components/ui/Select";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { newIdempotencyKey } from "@/lib/api/client";
import { createEquipmentPurchase } from "@/lib/api/equipment";
import { ApiError, apiErrorMessage } from "@/lib/api/error";
import {
  formatAmountText,
  formatMoney,
  formatNumber,
  toIsoDate,
} from "@/lib/format";
import { LIVE_VALIDATION_MODE, purchaseHeaderSchema } from "@/lib/validation";

import { shortfall, type EquipmentStockView } from "../../lib/useEquipment";

type DraftLine = { equipmentTypeId: string; quantity: string; price: string };

const parseInteger = (text: string) => Number(text.replace(/\D/g, "")) || 0;

const purchaseSchema = purchaseHeaderSchema.extend({
  notes: z.string().trim(),
});

export function EquipmentPurchaseForm({
  formId,
  stock,
  lastPrices,
  fillShortfall,
  onSaved,
}: {
  formId: string;
  stock: EquipmentStockView[];
  /** Latest unit price paid per equipment type id. */
  lastPrices: Map<string, number>;
  fillShortfall: boolean;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [idempotencyKey, setIdempotencyKey] = useState(newIdempotencyKey);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const lineFor = (item: EquipmentStockView, quantity = 0): DraftLine => ({
    equipmentTypeId: item.equipmentTypeId ?? "",
    quantity: quantity > 0 ? formatNumber(quantity) : "",
    price: formatNumber(lastPrices.get(item.equipmentTypeId ?? "") ?? 0),
  });

  const firstUnused = (used: DraftLine[]) =>
    stock.find(
      (item) =>
        !used.some((line) => line.equipmentTypeId === item.equipmentTypeId)
    ) ?? stock[0];

  const {
    register,
    handleSubmit,
    formState: { errors: headerErrors },
  } = useForm({
    resolver: zodResolver(purchaseSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { date: "", supplier: "", phone: "", notes: "" },
  });
  const [lines, setLines] = useState<DraftLine[]>(() => {
    const short = stock.filter((item) => shortfall(item) > 0);
    return fillShortfall && short.length > 0
      ? short.map((item) => lineFor(item, shortfall(item)))
      : stock[0]
        ? [lineFor(stock[0])]
        : [];
  });
  const [errors, setErrors] = useState<string[]>([]);

  const itemOf = (id: string) =>
    stock.find((item) => item.equipmentTypeId === id);
  const parsed = lines.map((line) => ({
    equipmentTypeId: line.equipmentTypeId,
    quantity: parseInteger(line.quantity),
    unitPrice: parseInteger(line.price),
  }));
  const total = parsed.reduce(
    (sum, line) => sum + line.quantity * line.unitPrice,
    0
  );
  const update = (index: number, patch: Partial<DraftLine>) =>
    setLines(
      lines.map((line, i) => (i === index ? { ...line, ...patch } : line))
    );

  const save = handleSubmit(async ({ date, supplier, phone, notes }) => {
    setSubmitError(null);
    const problems = [
      ...(lines.length === 0 ? ["Thêm ít nhất một dòng dụng cụ."] : []),
      ...(parsed.some((line) => line.quantity <= 0 || line.unitPrice <= 0)
        ? ["Mỗi dòng cần số lượng và đơn giá lớn hơn 0."]
        : []),
      ...(new Set(lines.map((line) => line.equipmentTypeId)).size !==
      lines.length
        ? ["Mỗi dụng cụ chỉ ghi một dòng."]
        : []),
    ];
    setErrors(problems);
    if (problems.length > 0) return;

    const isoDate = toIsoDate(date);
    if (!isoDate) {
      setErrors(["Ngày nhập không hợp lệ."]);
      return;
    }

    try {
      const purchase = await createEquipmentPurchase(idempotencyKey, {
        enteredAt: `${isoDate}T00:00:00+07:00`,
        supplierName: supplier,
        supplierPhone: phone || undefined,
        notes: notes || undefined,
        lines: parsed,
      });
      showToast(
        `Đã lưu ${purchase.code}: ${parsed.length} loại, tăng sở hữu và sẵn sàng tương ứng`
      );
      onSaved();
    } catch (error) {
      if (error instanceof ApiError && error.status < 500) {
        setIdempotencyKey(newIdempotencyKey());
      }
      setSubmitError(apiErrorMessage(error));
    }
  });

  const { offset, pageItems, pagination } = usePagination(
    lines,
    PAGE_SIZE.EntryLines
  );

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Thông tin phiếu</h3>
        <div className="l-grid l-grid-3">
          <TextField
            id="equipment-purchase-date"
            label="Ngày nhập"
            placeholder="dd/mm/yyyy"
            {...register("date")}
            error={headerErrors.date?.message}
          />
          <TextField
            id="equipment-purchase-supplier"
            label="Nhà cung cấp"
            placeholder="Inox Thành Tâm"
            {...register("supplier")}
            error={headerErrors.supplier?.message}
            hint="Mua ở chợ có thể bỏ trống SĐT."
          />
          <TextField
            id="equipment-purchase-phone"
            label="SĐT nhà cung cấp"
            type="tel"
            inputMode="tel"
            {...register("phone")}
            error={headerErrors.phone?.message}
          />
        </div>
        <TextField
          id="equipment-purchase-notes"
          label="Ghi chú"
          {...register("notes")}
          error={headerErrors.notes?.message}
        />
      </section>

      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Dụng cụ mua</h3>
        <div className="purchase-lines">
          <div className="purchase-line is-head" aria-hidden="true">
            <span>Dụng cụ</span>
            <span className="is-num">Số lượng</span>
            <span className="is-num">Đơn giá (đ)</span>
            <span className="is-num">Thành tiền</span>
            <span />
          </div>
          {pageItems.map((line, position) => {
            const index = offset + position;
            const item = itemOf(line.equipmentTypeId);
            const duplicate =
              lines.findIndex(
                (other) => other.equipmentTypeId === line.equipmentTypeId
              ) !== index;
            return (
              <div key={index} className="purchase-line">
                <div className="purchase-line-name">
                  <Select
                    aria-label={`Dụng cụ dòng ${index + 1}`}
                    value={line.equipmentTypeId}
                    options={stock.map((option) => ({
                      value: option.equipmentTypeId ?? "",
                      label: option.name ?? "",
                    }))}
                    onValueChange={(value) => {
                      update(index, {
                        equipmentTypeId: value,
                        price: formatNumber(
                          lastPrices.get(value) ?? parseInteger(line.price)
                        ),
                      });
                    }}
                  />
                  {item ? (
                    <small className="text-soft">
                      Sẵn sàng {formatNumber(item.readyQuantity ?? 0)} / tối
                      thiểu {formatNumber(item.minimumQuantity ?? 0)}{" "}
                      {item.unit}
                    </small>
                  ) : null}
                  {duplicate ? (
                    <small className="field-error">Trùng dòng phía trên</small>
                  ) : null}
                </div>
                <label className="purchase-line-field">
                  <span>Số lượng ({item?.unit})</span>
                  <input
                    inputMode="numeric"
                    className={
                      line.quantity === "" || parsed[index].quantity > 0
                        ? "input-cell"
                        : "input-cell has-error"
                    }
                    value={line.quantity}
                    placeholder="0"
                    onChange={(event) =>
                      update(index, {
                        quantity: formatAmountText(event.target.value),
                      })
                    }
                  />
                </label>
                <label className="purchase-line-field">
                  <span>Đơn giá (đ)</span>
                  <input
                    inputMode="numeric"
                    className={
                      parsed[index].unitPrice > 0
                        ? "input-cell"
                        : "input-cell has-error"
                    }
                    value={line.price}
                    onChange={(event) =>
                      update(index, {
                        price: formatAmountText(event.target.value),
                      })
                    }
                  />
                </label>
                <span className="purchase-line-total">
                  {formatMoney(
                    parsed[index].quantity * parsed[index].unitPrice
                  )}
                </span>
                <Button
                  size="sm"
                  variant="text"
                  aria-label={`Xóa dòng ${index + 1}`}
                  disabled={lines.length === 1}
                  onClick={() => setLines(lines.filter((_, i) => i !== index))}
                >
                  <CloseIcon size={16} />
                </Button>
              </div>
            );
          })}
        </div>
        <Pagination
          {...pagination}
          label="Phân trang dòng dụng cụ"
          problems={parsed.flatMap((line, index) =>
            line.quantity <= 0 || line.unitPrice <= 0 ? [index] : []
          )}
        />
        <div className="l-between">
          <Button
            disabled={lines.length >= stock.length}
            onClick={() => {
              setLines([...lines, lineFor(firstUnused(lines))]);
              pagination.onPageChange(
                Math.floor(lines.length / PAGE_SIZE.EntryLines)
              );
            }}
          >
            <PlusIcon size={18} />
            Thêm dòng
          </Button>
          <p className="purchase-sum">
            Tổng phiếu <b>{formatMoney(total)}</b>
          </p>
        </div>
      </section>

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
