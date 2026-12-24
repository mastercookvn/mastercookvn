"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { unitName } from "@/constants/inventory";
import { CloseIcon, PlusIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { Select } from "@/components/ui/Select";
import { formatAmountText, formatMoney, formatNumber } from "@/lib/format";
import { parseAmountText } from "@/lib/validation";

import { parseQuantity } from "../../lib/inventoryMonth";
import { PriceDeviationFlag } from "./PriceDeviationFlag";

export type DraftLine = {
  ingredientId: string;
  quantity: string;
  price: string;
};

/** An ingredient a line can pick: active catalog entries plus stopped ones already on the purchase being edited. */
export type IngredientOption = {
  id: string;
  name: string;
  standardUnit: string;
  /** Undefined for a stopped ingredient kept from the saved purchase. */
  currentPrice: number | undefined;
};

export const parseLine = (line: DraftLine) => ({
  ingredientId: line.ingredientId,
  quantity: parseQuantity(line.quantity),
  unitPrice: line.price.trim() === "" ? null : parseAmountText(line.price),
});

/** Each line amount is rounded to whole VND, as Spring stores it. */
export const lineAmount = (line: DraftLine) => {
  const { quantity, unitPrice } = parseLine(line);
  return Math.round((quantity ?? 0) * (unitPrice ?? 0));
};

export function PurchaseLinesTable({
  lines,
  options,
  onChange,
}: {
  lines: DraftLine[];
  options: IngredientOption[];
  onChange: (lines: DraftLine[]) => void;
}) {
  const optionOf = (id: string) => options.find((option) => option.id === id);
  const update = (index: number, patch: Partial<DraftLine>) =>
    onChange(
      lines.map((line, i) => (i === index ? { ...line, ...patch } : line))
    );
  const blankLine = (): DraftLine => {
    const unused =
      options.find(
        (option) => !lines.some((line) => line.ingredientId === option.id)
      ) ?? options[0];
    return {
      ingredientId: unused.id,
      quantity: "",
      price: formatNumber(unused.currentPrice ?? 0),
    };
  };
  const total = lines.reduce((sum, line) => sum + lineAmount(line), 0);
  const { offset, pageItems, pagination } = usePagination(
    lines,
    PAGE_SIZE.EntryLines
  );

  return (
    <section className="card l-stack">
      <h3 className="card-title card-title-flush">Nguyên liệu mua</h3>
      <div className="purchase-lines">
        <div className="purchase-line is-ingredient is-head" aria-hidden="true">
          <span>Nguyên liệu</span>
          <span>Đơn vị chuẩn</span>
          <span className="is-num">Lượng</span>
          <span className="is-num">Đơn giá (đ)</span>
          <span className="is-num">Thành tiền</span>
          <span />
        </div>
        {pageItems.map((line, position) => {
          const index = offset + position;
          const option = optionOf(line.ingredientId);
          const parsed = parseLine(line);
          const duplicate =
            lines.findIndex(
              (other) => other.ingredientId === line.ingredientId
            ) !== index;
          return (
            <div key={index} className="purchase-line is-ingredient">
              <div className="purchase-line-name">
                <Select
                  aria-label={`Nguyên liệu dòng ${index + 1}`}
                  value={line.ingredientId}
                  options={options.map((item) => ({
                    value: item.id,
                    label: item.name,
                  }))}
                  onValueChange={(ingredientId) =>
                    update(index, {
                      ingredientId,
                      price: formatNumber(
                        optionOf(ingredientId)?.currentPrice ??
                          parsed.unitPrice ??
                          0
                      ),
                    })
                  }
                />
                {duplicate ? (
                  <small className="field-error">Trùng dòng phía trên</small>
                ) : option?.currentPrice === undefined ? (
                  <small className="text-soft">Nguyên liệu đã ngừng dùng</small>
                ) : (
                  <small className="text-soft">
                    Giá hiện hành {formatMoney(option.currentPrice)} /{" "}
                    {unitName(option.standardUnit)}{" "}
                    {parsed.unitPrice === null ? null : (
                      <PriceDeviationFlag
                        price={parsed.unitPrice}
                        current={option.currentPrice}
                      />
                    )}
                  </small>
                )}
              </div>
              <span className="purchase-line-field">
                {unitName(option?.standardUnit)}
              </span>
              <label className="purchase-line-field">
                <span>Lượng ({unitName(option?.standardUnit)})</span>
                <input
                  inputMode="decimal"
                  className={
                    line.quantity === "" || (parsed.quantity ?? 0) > 0
                      ? "input-cell"
                      : "input-cell has-error"
                  }
                  placeholder="0"
                  value={line.quantity}
                  onChange={(event) =>
                    update(index, { quantity: event.target.value })
                  }
                />
              </label>
              <label className="purchase-line-field">
                <span>Đơn giá (đ)</span>
                <input
                  inputMode="numeric"
                  className={
                    parsed.unitPrice === null
                      ? "input-cell has-error"
                      : "input-cell"
                  }
                  placeholder="0"
                  value={line.price}
                  onChange={(event) =>
                    update(index, {
                      price: formatAmountText(event.target.value),
                    })
                  }
                />
              </label>
              <span className="purchase-line-total">
                {formatMoney(lineAmount(line))}
              </span>
              <Button
                size="sm"
                variant="text"
                aria-label={`Xóa dòng ${index + 1}`}
                disabled={lines.length === 1}
                onClick={() => onChange(lines.filter((_, i) => i !== index))}
              >
                <CloseIcon size={16} />
              </Button>
            </div>
          );
        })}
      </div>
      <Pagination
        {...pagination}
        label="Phân trang dòng nguyên liệu"
        problems={lines.flatMap((line, index) => {
          const { quantity, unitPrice } = parseLine(line);
          return !quantity || quantity < 0 || unitPrice === null ? [index] : [];
        })}
      />
      <div className="l-between">
        <Button
          disabled={lines.length >= options.length}
          onClick={() => {
            onChange([...lines, blankLine()]);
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
  );
}
