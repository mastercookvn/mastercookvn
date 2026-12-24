"use client";

import { Suspense, useState } from "react";

import { unitName } from "@/constants/inventory";
import { Alert } from "@/components/ui/Alert";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelToolbar } from "@/components/ui/PanelToolbar";
import { Skeleton } from "@/components/ui/Skeleton";
import { useToast } from "@/components/ui/Toast";
import { ROLE, type Role } from "@/constants/roles";
import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";
import { newIdempotencyKey } from "@/lib/api/client";
import { ApiError, apiErrorMessage } from "@/lib/api/error";
import {
  closeInventoryPeriod,
  reopenInventoryPeriod,
  returnInventoryCount,
} from "@/lib/api/inventory";

import { formatMonth } from "../../lib/inventoryMonth";
import {
  useInventoryPeriod,
  type PeriodWorkspace,
} from "../../lib/useInventory";
import { MonthSwitcher, useInventoryMonth } from "../period/MonthSwitcher";
import { PeriodStatusBadge } from "../period/PeriodStatusBadge";
import { ClosePeriodDialog } from "./ClosePeriodDialog";
import { PeriodKpis } from "./PeriodKpis";
import { PeriodValuationTable } from "./PeriodValuationTable";
import { ReasonDialog } from "./ReasonDialog";
import { TargetFoodCostSuggestion } from "./TargetFoodCostSuggestion";

const TITLE = "Chốt kỳ food cost";

const DIALOG = {
  None: "none",
  Close: "close",
  Return: "return",
  Reopen: "reopen",
} as const;

type OpenDialog = (typeof DIALOG)[keyof typeof DIALOG];

export function ClosingPanel({ roles }: { roles: Role[] }) {
  return (
    <Suspense fallback={<Skeleton className="h-96" />}>
      <MonthClosing roles={roles} />
    </Suspense>
  );
}

function MonthClosing({ roles }: { roles: Role[] }) {
  const [month, setMonth] = useInventoryMonth();
  if (!month) return <Skeleton className="h-96" />;
  return (
    <ClosingOfMonth month={month} onMonthChange={setMonth} roles={roles} />
  );
}

function ClosingOfMonth({
  month,
  onMonthChange,
  roles,
}: {
  month: string;
  onMonthChange: (month: string) => void;
  roles: Role[];
}) {
  const { state, reload } = useInventoryPeriod(month);
  return (
    <ApiResourceGate title={TITLE} state={state} onRetry={reload}>
      {(workspace) => (
        <PeriodClosing
          workspace={workspace}
          onMonthChange={onMonthChange}
          isManager={roles.includes(ROLE.BranchManager)}
          reload={reload}
        />
      )}
    </ApiResourceGate>
  );
}

function PeriodClosing({
  workspace,
  onMonthChange,
  isManager,
  reload,
}: {
  workspace: PeriodWorkspace;
  onMonthChange: (month: string) => void;
  isManager: boolean;
  reload: () => void;
}) {
  const { month, period, lines } = workspace;
  const showToast = useToast();
  const [dialog, setDialog] = useState<OpenDialog>(DIALOG.None);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  /** One key per close or reopen action, reused when that action is retried. */
  const [idempotencyKey, setIdempotencyKey] = useState(newIdempotencyKey);
  const awaitingClose =
    period?.status === INVENTORY_PERIOD_STATUS.AwaitingClose;
  const closed = period?.status === INVENTORY_PERIOD_STATUS.Closed;

  const run = async (
    action: () => Promise<unknown>,
    success: () => string,
    keyed: boolean
  ) => {
    setError(null);
    setBusy(true);
    try {
      await action();
      showToast(success());
      if (keyed) setIdempotencyKey(newIdempotencyKey());
      reload();
    } catch (failure) {
      if (keyed && failure instanceof ApiError && failure.status < 500) {
        setIdempotencyKey(newIdempotencyKey());
      }
      setError(apiErrorMessage(failure));
    } finally {
      setBusy(false);
    }
  };

  const close = () =>
    run(
      () => closeInventoryPeriod(month, idempotencyKey),
      () => `Đã chốt kỳ ${formatMonth(month)}`,
      true
    );

  const returnToCount = (reason: string) =>
    run(
      () => returnInventoryCount(month, { reason }),
      () => `Đã trả kỳ ${formatMonth(month)} về cho thủ kho kiểm kê lại`,
      false
    );

  const reopen = (reason: string) => {
    let later: string[] = [];
    return run(
      async () => {
        const result = await reopenInventoryPeriod(month, idempotencyKey, {
          reason,
        });
        later = result.invalidatedLaterMonths ?? [];
      },
      () =>
        later.length > 0
          ? `Đã mở lại kỳ ${formatMonth(month)}; các kỳ ${later.map(formatMonth).join(", ")} cũng về nháp`
          : `Đã mở lại kỳ ${formatMonth(month)}`,
      true
    );
  };

  return (
    <>
      <PanelToolbar
        hint="Đơn giá tồn bình quân tháng; chi phí tiêu thụ = đầu + nhập − cuối."
        actions={
          <>
            <ExportButton
              title={`Chi phí nguyên liệu tiêu thụ tháng ${formatMonth(month)}`}
              columns={[
                "Nguyên liệu",
                "Giá trị đầu kỳ (đồng)",
                "Giá trị nhập (đồng)",
                "Đơn giá tồn (đồng)",
                "Lượng cuối kỳ",
                "Đơn vị",
                "Giá trị cuối kỳ (đồng)",
                "Giá trị tiêu thụ (đồng)",
              ]}
              rows={lines.map((line) => [
                line.ingredientName ?? "",
                line.openingValue ?? "",
                line.purchasedValue ?? 0,
                line.averageUnitPrice ?? "",
                line.actualClosingQuantity ?? "",
                unitName(line.standardUnit),
                line.closingValue ?? "",
                line.consumptionCost ?? "",
              ])}
            />
            {awaitingClose ? (
              <>
                <Button
                  disabled={busy}
                  onClick={() => setDialog(DIALOG.Return)}
                >
                  Trả về kiểm kê
                </Button>
                <Button
                  variant="primary"
                  disabled={busy}
                  onClick={() => setDialog(DIALOG.Close)}
                >
                  Chốt kỳ
                </Button>
              </>
            ) : null}
            {closed ? (
              <Button disabled={busy} onClick={() => setDialog(DIALOG.Reopen)}>
                Mở lại kỳ
              </Button>
            ) : null}
          </>
        }
      >
        <MonthSwitcher month={month} onChange={onMonthChange} />
        <PeriodStatusBadge period={period} />
      </PanelToolbar>

      {error ? <Alert tone="error">{error}</Alert> : null}
      {!awaitingClose && !closed ? (
        <Alert tone="wait">
          Thủ kho chưa nộp kiểm kê tháng {formatMonth(month)}. Kỳ chỉ chốt được
          khi đã ở trạng thái Chờ chốt.
        </Alert>
      ) : null}

      <PeriodKpis period={period} announceUnclosed={awaitingClose} />
      {lines.length === 0 ? (
        <EmptyState>Tháng {formatMonth(month)} chưa có nguyên liệu.</EmptyState>
      ) : (
        <PeriodValuationTable
          lines={lines}
          totalConsumption={closed ? period?.consumptionCost : undefined}
        />
      )}
      {closed ? (
        isManager ? (
          <TargetFoodCostSuggestion month={month} />
        ) : (
          <Alert tone="info">
            Đã chốt. Quản lý cơ sở quyết định có dùng food cost thực tế làm mục
            tiêu tháng sau hay không; hệ thống không tự ghi đè mục tiêu.
          </Alert>
        )
      ) : null}

      <ClosePeriodDialog
        month={month}
        open={dialog === DIALOG.Close}
        onOpenChange={(open) => setDialog(open ? DIALOG.Close : DIALOG.None)}
        onConfirm={() => void close()}
      />
      <ReasonDialog
        id="inventory-return-reason"
        open={dialog === DIALOG.Return}
        onOpenChange={(open) => setDialog(open ? DIALOG.Return : DIALOG.None)}
        title={`Trả kỳ ${formatMonth(month)} về kiểm kê`}
        confirmLabel="Trả về thủ kho"
        description="Kỳ quay về nháp để thủ kho sửa phiếu nhập hoặc kiểm kê rồi nộp lại."
        onConfirm={(reason) => void returnToCount(reason)}
      />
      <ReasonDialog
        id="inventory-reopen-reason"
        open={dialog === DIALOG.Reopen}
        onOpenChange={(open) => setDialog(open ? DIALOG.Reopen : DIALOG.None)}
        title={`Mở lại kỳ ${formatMonth(month)}`}
        confirmLabel="Mở lại kỳ"
        description="Chỉ mở lại được kỳ đã chốt gần nhất. Kỳ về nháp; các kỳ sau cũng về nháp và phải chốt lại theo thứ tự tháng."
        onConfirm={(reason) => void reopen(reason)}
      />
    </>
  );
}
