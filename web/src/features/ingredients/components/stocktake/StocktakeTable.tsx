"use client";

import { Suspense, useState } from "react";

import { unitName } from "@/constants/inventory";
import { Alert } from "@/components/ui/Alert";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { Skeleton } from "@/components/ui/Skeleton";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";
import { apiErrorMessage } from "@/lib/api/error";
import { saveInventoryCount } from "@/lib/api/inventory";
import { formatDecimal } from "@/lib/format";

import {
  formatMonth,
  formatQuantity,
  parseQuantity,
  previousMonth,
} from "../../lib/inventoryMonth";
import {
  isKnown,
  useInventoryPeriod,
  type InventoryLineView,
  type PeriodWorkspace,
} from "../../lib/useInventory";
import { MonthSwitcher, useInventoryMonth } from "../period/MonthSwitcher";
import { PeriodStatusBadge } from "../period/PeriodStatusBadge";
import { OpeningStockCard } from "./OpeningStockCard";

const TITLE = "Kiểm kê nguyên liệu";

type CountDraft = { quantity: string; notes: string };

/** Names enough to start with; the rest show as "Chưa đếm". */
const NAMED_MISSING = 5;

export function StocktakeTable() {
  return (
    <Suspense fallback={<Skeleton className="h-96" />}>
      <MonthStocktake />
    </Suspense>
  );
}

function MonthStocktake() {
  const [month, setMonth] = useInventoryMonth();
  if (!month) return <Skeleton className="h-96" />;
  return <StocktakeOfMonth month={month} onMonthChange={setMonth} />;
}

function StocktakeOfMonth({
  month,
  onMonthChange,
}: {
  month: string;
  onMonthChange: (month: string) => void;
}) {
  const { state, reload } = useInventoryPeriod(month);
  return (
    <ApiResourceGate title={TITLE} state={state} onRetry={reload}>
      {(workspace) => (
        <PeriodStocktake
          key={workspace.month}
          workspace={workspace}
          onMonthChange={onMonthChange}
          reload={reload}
        />
      )}
    </ApiResourceGate>
  );
}

const maxQuantity = (line: InventoryLineView) =>
  (line.openingQuantity ?? 0) + (line.purchasedQuantity ?? 0);

function PeriodStocktake({
  workspace,
  onMonthChange,
  reload,
}: {
  workspace: PeriodWorkspace;
  onMonthChange: (month: string) => void;
  reload: () => void;
}) {
  const { month, period, lines, firstPeriod } = workspace;
  const showToast = useToast();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [drafts, setDrafts] = useState<Record<string, CountDraft>>(() =>
    Object.fromEntries(
      lines.map((line) => [
        line.ingredientId ?? "",
        {
          quantity: isKnown(line.actualClosingQuantity)
            ? formatQuantity(line.actualClosingQuantity)
            : "",
          notes: line.notes ?? "",
        },
      ])
    )
  );

  const closed = period?.status === INVENTORY_PERIOD_STATUS.Closed;
  const openingKnown = lines.every((line) => isKnown(line.openingQuantity));
  const editable = !closed && openingKnown;
  const draftOf = (line: InventoryLineView) =>
    drafts[line.ingredientId ?? ""] ?? { quantity: "", notes: "" };
  const update = (line: InventoryLineView, patch: Partial<CountDraft>) =>
    setDrafts({
      ...drafts,
      [line.ingredientId ?? ""]: { ...draftOf(line), ...patch },
    });
  const problemOf = (line: InventoryLineView) => {
    const text = draftOf(line).quantity;
    if (text.trim() === "") return null;
    const quantity = parseQuantity(text);
    if (quantity === null) return "Lượng không hợp lệ";
    if (quantity > maxQuantity(line)) return "Vượt đầu + nhập";
    return null;
  };
  const counted = lines.filter(
    (line) => parseQuantity(draftOf(line).quantity) !== null
  );

  const save = async (submit: boolean) => {
    setError(null);
    if (lines.some((line) => problemOf(line) !== null)) {
      setError("Sửa các dòng báo lỗi trước khi lưu.");
      return;
    }
    if (submit && counted.length < lines.length) {
      const missing = lines.filter((line) => !counted.includes(line));
      setError(
        `Còn ${missing.length} nguyên liệu chưa nhập lượng thực tế: ${missing
          .slice(0, NAMED_MISSING)
          .map((line) => line.ingredientName)
          .join(", ")}${missing.length > NAMED_MISSING ? "…" : "."}`
      );
      return;
    }
    setSaving(true);
    try {
      await saveInventoryCount(month, {
        submit,
        lines: counted.map((line) => ({
          ingredientId: line.ingredientId ?? "",
          actualClosingQuantity: parseQuantity(draftOf(line).quantity) ?? 0,
          notes: draftOf(line).notes.trim() || undefined,
        })),
      });
      showToast(
        submit
          ? `Đã nộp kiểm kê tháng ${formatMonth(month)}, kỳ chuyển sang Chờ chốt`
          : `Đã lưu tạm kiểm kê tháng ${formatMonth(month)}`
      );
      reload();
    } catch (failure) {
      setError(apiErrorMessage(failure));
    } finally {
      setSaving(false);
    }
  };

  return (
    <DataTable
      label="Kiểm kê nguyên liệu"
      searchPlaceholder="Tìm theo tên nguyên liệu"
      filters={
        <>
          <MonthSwitcher month={month} onChange={onMonthChange} />
          <PeriodStatusBadge period={period} />
        </>
      }
      hint="Nhập lượng tồn thực tế cuối tháng. Lượng cuối không vượt tồn đầu cộng lượng nhập."
      actions={
        <>
          <ExportButton
            title={`Bảng kiểm kê nguyên liệu tháng ${formatMonth(month)}`}
            columns={[
              "Nguyên liệu",
              "Đơn vị",
              "Tồn đầu kỳ",
              "Tổng nhập",
              "Tồn tối đa",
              "Lượng đếm thực tế",
              "Ghi chú",
            ]}
            rows={lines.map((line) => [
              line.ingredientName ?? "",
              unitName(line.standardUnit),
              line.openingQuantity ?? "",
              line.purchasedQuantity ?? 0,
              maxQuantity(line),
              draftOf(line).quantity,
              draftOf(line).notes,
            ])}
          />
          {editable && lines.length > 0 ? (
            <>
              <Button disabled={saving} onClick={() => void save(false)}>
                Lưu tạm
              </Button>
              <Button
                variant="primary"
                disabled={saving}
                onClick={() => void save(true)}
              >
                Gửi kế toán chốt
              </Button>
            </>
          ) : null}
        </>
      }
      notice={
        <>
          {error ? <Alert tone="error">{error}</Alert> : null}
          {closed ? (
            <Alert tone="info">
              Kỳ đã chốt, kiểm kê bị khóa. Cần sửa thì kế toán mở lại kỳ ở tab
              Chốt kỳ.
            </Alert>
          ) : !openingKnown ? (
            <Alert tone="wait">
              Kỳ tháng {formatMonth(previousMonth(month))} chưa chốt nên chưa có
              tồn đầu kỳ. Kiểm kê tháng {formatMonth(month)} sau khi kế toán
              chốt tháng trước.
            </Alert>
          ) : null}
          {firstPeriod && !closed ? (
            <OpeningStockCard month={month} lines={lines} onSaved={reload} />
          ) : null}
        </>
      }
      emptyText={`Chưa có nguyên liệu đang dùng nào để kiểm kê trong tháng ${formatMonth(month)}.`}
      rowProblems={lines.map((line) => problemOf(line) !== null)}
      columns={[
        "Nguyên liệu",
        num("Tồn đầu"),
        num("Tổng nhập"),
        num("Tối đa"),
        num("Lượng thực tế"),
        "Ghi chú",
      ]}
      rows={lines.map((line) => {
        const problem = problemOf(line);
        const draft = draftOf(line);
        return [
          <>
            {line.ingredientName}{" "}
            <span className="text-soft">({unitName(line.standardUnit)})</span>
          </>,
          isKnown(line.openingQuantity)
            ? formatDecimal(line.openingQuantity)
            : "Chưa có",
          formatDecimal(line.purchasedQuantity ?? 0),
          isKnown(line.openingQuantity) ? formatDecimal(maxQuantity(line)) : "",
          editable ? (
            <div key="count" className="l-stack gap-0.5">
              <input
                inputMode="decimal"
                className={problem ? "input-cell has-error" : "input-cell"}
                value={draft.quantity}
                placeholder="Chưa đếm"
                aria-label={`Lượng thực tế ${line.ingredientName}`}
                onChange={(event) =>
                  update(line, { quantity: event.target.value })
                }
              />
              {problem ? (
                <small className="field-error">{problem}</small>
              ) : null}
            </div>
          ) : (
            draft.quantity || "Chưa đếm"
          ),
          editable ? (
            <input
              key="notes"
              className="input-cell is-text"
              value={draft.notes}
              maxLength={2000}
              aria-label={`Ghi chú ${line.ingredientName}`}
              onChange={(event) => update(line, { notes: event.target.value })}
            />
          ) : (
            <span key="notes" className="text-small text-soft">
              {draft.notes}
            </span>
          ),
        ];
      })}
    />
  );
}
