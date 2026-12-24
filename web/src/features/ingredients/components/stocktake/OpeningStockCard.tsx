"use client";

import { useState } from "react";

import { unitName } from "@/constants/inventory";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { apiErrorMessage } from "@/lib/api/error";
import { setOpeningStock } from "@/lib/api/inventory";
import { formatAmountText, formatMoney, formatNumber } from "@/lib/format";
import { parseAmountText } from "@/lib/validation";

import {
  formatMonth,
  formatQuantity,
  parseQuantity,
} from "../../lib/inventoryMonth";
import type { InventoryLineView } from "../../lib/useInventory";

type OpeningDraft = { quantity: string; price: string };

/** UC-KHO-02 alternative 1a: the first period's opening stock is typed in once; later months inherit the previous closing. */
export function OpeningStockCard({
  month,
  lines,
  onSaved,
}: {
  month: string;
  lines: InventoryLineView[];
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [drafts, setDrafts] = useState<Record<string, OpeningDraft>>(() =>
    Object.fromEntries(
      lines.map((line) => {
        const quantity = line.openingQuantity ?? 0;
        const value = line.openingValue ?? 0;
        return [
          line.ingredientId ?? "",
          {
            quantity: formatQuantity(quantity),
            price: formatNumber(
              quantity > 0 ? Math.round(value / quantity) : 0
            ),
          },
        ];
      })
    )
  );
  const draftOf = (line: InventoryLineView) =>
    drafts[line.ingredientId ?? ""] ?? { quantity: "0", price: "0" };
  const update = (line: InventoryLineView, patch: Partial<OpeningDraft>) =>
    setDrafts({
      ...drafts,
      [line.ingredientId ?? ""]: { ...draftOf(line), ...patch },
    });

  const save = async () => {
    setError(null);
    const parsed = lines.map((line) => ({
      ingredientId: line.ingredientId ?? "",
      quantity: parseQuantity(draftOf(line).quantity),
      unitPrice: parseAmountText(draftOf(line).price),
    }));
    if (parsed.some((line) => line.quantity === null)) {
      setError("Nhập lượng tồn ban đầu hợp lệ cho mọi dòng (0 nếu không có).");
      return;
    }
    setSaving(true);
    try {
      await setOpeningStock(month, {
        lines: parsed.map((line) => ({
          ingredientId: line.ingredientId,
          quantity: line.quantity ?? 0,
          unitPrice: line.unitPrice,
        })),
      });
      showToast(`Đã lưu tồn ban đầu tháng ${formatMonth(month)}`);
      onSaved();
    } catch (failure) {
      setError(apiErrorMessage(failure));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="card l-stack">
      <div className="l-between">
        <h3 className="card-title card-title-flush">
          Tồn ban đầu (kỳ đầu tiên)
        </h3>
        <Button disabled={saving} onClick={() => void save()}>
          Lưu tồn ban đầu
        </Button>
      </div>
      <p className="text-small text-soft">
        Chỉ nhập một lần cho tháng đầu tiên dùng hệ thống. Các tháng sau lấy tồn
        cuối của tháng trước.
      </p>
      {error ? <Alert tone="error">{error}</Alert> : null}
      <DataTable
        rowProblems={lines.map(
          (line) => parseQuantity(draftOf(line).quantity) === null
        )}
        searchable={false}
        columns={[
          "Nguyên liệu",
          num("Lượng tồn đầu"),
          num("Đơn giá (đ)"),
          num("Giá trị"),
        ]}
        rows={lines.map((line) => {
          const draft = draftOf(line);
          const quantity = parseQuantity(draft.quantity);
          return [
            <>
              {line.ingredientName}{" "}
              <span className="text-soft">({unitName(line.standardUnit)})</span>
            </>,
            <input
              key="quantity"
              inputMode="decimal"
              className={
                quantity === null ? "input-cell has-error" : "input-cell"
              }
              value={draft.quantity}
              aria-label={`Lượng tồn đầu ${line.ingredientName}`}
              onChange={(event) =>
                update(line, { quantity: event.target.value })
              }
            />,
            <input
              key="price"
              inputMode="numeric"
              className="input-cell"
              value={draft.price}
              aria-label={`Đơn giá tồn đầu ${line.ingredientName}`}
              onChange={(event) =>
                update(line, {
                  price: formatAmountText(event.target.value),
                })
              }
            />,
            formatMoney((quantity ?? 0) * parseAmountText(draft.price)),
          ];
        })}
      />
    </section>
  );
}
