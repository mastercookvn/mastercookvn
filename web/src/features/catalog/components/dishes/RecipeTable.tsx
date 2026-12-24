"use client";

import { useEffect, useRef, useState } from "react";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { unitName } from "@/constants/inventory";
import { CloseIcon, PlusIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { Combobox } from "@/components/ui/Combobox";
import { cn } from "@/lib/utils";
import { formatMoney } from "@/lib/format";
import type { Ingredient } from "@/models/inventory";

import {
  draftRecipeLine,
  isBlankLine,
  parseQuantity,
  recipeLineError,
  type DraftRecipeLine,
} from "../../lib/recipeDraft";

const nameInputId = (line: DraftRecipeLine) => `recipe-name-${line.id}`;
const quantityInputId = (line: DraftRecipeLine) => `recipe-quantity-${line.id}`;
const errorId = (line: DraftRecipeLine) => `recipe-error-${line.id}`;

/** Định lượng for one standard table; cost uses the current ingredient price. */
export function RecipeTable({
  lines,
  ingredients,
  showErrors,
  onChange,
}: {
  lines: DraftRecipeLine[];
  ingredients: Ingredient[];
  showErrors: boolean;
  onChange: (lines: DraftRecipeLine[]) => void;
}) {
  const [focusRequest, setFocusRequest] = useState<{ id: string } | null>(null);
  const table = useRef<HTMLDivElement>(null);
  const firstErrorIndex = showErrors ? lines.findIndex(recipeLineError) : -1;
  const { offset, pageItems, pagination } = usePagination(
    lines,
    PAGE_SIZE.EntryLines,
    { focusIndex: firstErrorIndex }
  );

  useEffect(() => {
    if (!focusRequest) return;
    table.current
      ?.querySelector<HTMLInputElement>(`#${focusRequest.id}`)
      ?.focus();
  }, [focusRequest]);

  const update = (line: DraftRecipeLine, patch: Partial<DraftRecipeLine>) =>
    onChange(
      lines.map((other) =>
        other.id === line.id ? { ...other, ...patch } : other
      )
    );

  const addLine = () => {
    const blankIndex = lines.findIndex(isBlankLine);
    const target = blankIndex >= 0 ? lines[blankIndex] : draftRecipeLine();
    if (blankIndex < 0) onChange([...lines, target]);
    pagination.onPageChange(
      Math.floor(
        (blankIndex >= 0 ? blankIndex : lines.length) / PAGE_SIZE.EntryLines
      )
    );
    setFocusRequest({ id: nameInputId(target) });
  };

  return (
    <div className="l-stack gap-2">
      <div className="recipe-lines" ref={table}>
        <div className="recipe-line is-head" aria-hidden="true">
          <span>Nguyên liệu</span>
          <span>Lượng</span>
          <span className="is-num">Giá hiện hành</span>
          <span className="is-num">Chi phí</span>
          <span />
        </div>
        {pageItems.map((line, position) => {
          const lineNumber = offset + position + 1;
          const ingredient = ingredients.find(
            (option) => option.name === line.ingredient
          );
          const error = showErrors ? recipeLineError(line) : null;
          return (
            <div key={line.id} className="recipe-line">
              <Combobox
                id={nameInputId(line)}
                aria-label={`Nguyên liệu dòng ${lineNumber}`}
                aria-invalid={error?.field === "ingredient" || undefined}
                aria-describedby={error ? errorId(line) : undefined}
                placeholder="Gõ tên nguyên liệu"
                emptyText="Không có nguyên liệu này trong kho. Thêm ở Nguyên liệu › Danh mục."
                options={ingredients
                  .filter(
                    (option) =>
                      option.name === line.ingredient ||
                      !lines.some((other) => other.ingredient === option.name)
                  )
                  .map((option) => ({
                    value: option.name,
                    label: option.name,
                    meta: `${formatMoney(option.price)}/${unitName(option.unit)}`,
                  }))}
                value={line.ingredient}
                onValueChange={(name) => {
                  update(line, { ingredient: name });
                  if (name) setFocusRequest({ id: quantityInputId(line) });
                }}
              />
              <label className="recipe-quantity">
                <input
                  id={quantityInputId(line)}
                  className={cn(
                    "input-cell",
                    error?.field === "quantity" && "has-error"
                  )}
                  inputMode="decimal"
                  autoComplete="off"
                  aria-label={`Lượng dòng ${lineNumber}`}
                  aria-invalid={error?.field === "quantity" || undefined}
                  aria-describedby={error ? errorId(line) : undefined}
                  placeholder="0"
                  value={line.quantity}
                  onChange={(event) =>
                    update(line, { quantity: event.target.value })
                  }
                  onKeyDown={(event) => {
                    if (event.key !== "Enter") return;
                    event.preventDefault();
                    addLine();
                  }}
                />
                <span>{unitName(ingredient?.unit)}</span>
              </label>
              <span className="is-num text-soft">
                {ingredient
                  ? `${formatMoney(ingredient.price)}/${unitName(ingredient.unit)}`
                  : "—"}
              </span>
              <span className="is-num">
                {ingredient
                  ? formatMoney(parseQuantity(line.quantity) * ingredient.price)
                  : "—"}
              </span>
              <Button
                size="sm"
                variant="text"
                aria-label={`Xóa dòng ${lineNumber}`}
                onClick={() =>
                  onChange(lines.filter((other) => other.id !== line.id))
                }
              >
                <CloseIcon size={16} />
              </Button>
              {error ? (
                <span id={errorId(line)} className="recipe-line-error">
                  {error.text}
                </span>
              ) : null}
            </div>
          );
        })}
      </div>
      <Pagination {...pagination} label="Phân trang định lượng" />
      <Button
        size="sm"
        className="self-start"
        disabled={ingredients.length === 0}
        onClick={addLine}
      >
        <PlusIcon size={16} />
        Thêm nguyên liệu
      </Button>
    </div>
  );
}
