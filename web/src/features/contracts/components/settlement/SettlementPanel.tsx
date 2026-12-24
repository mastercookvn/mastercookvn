"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { EmptyState } from "@/components/ui/EmptyState";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import { MEAL_STATUS } from "@/constants/statuses";
import { closeMealSettlement } from "@/lib/remote/contracts";
import { awaitsCount, type Settlement } from "@/lib/backend/selectors";
import { formatMoney } from "@/lib/format";

import { RecordRefundDialog } from "../queues/RecordRefundDialog";
import { mealLabel, useContractView } from "../../lib/contractView";

export function SettlementLines({ settlement }: { settlement: Settlement }) {
  return (
    <>
      {settlement.obligation === null ? (
        <MoneyRow
          label="Giá trị bữa (gồm phụ lục)"
          value={formatMoney(settlement.currentValue)}
        />
      ) : (
        <MoneyRow
          label="Phần không hoàn sau khi hủy"
          value={formatMoney(settlement.obligation)}
        />
      )}
      {settlement.compensation ? (
        <MoneyRow
          label="Bồi thường dụng cụ"
          value={formatMoney(settlement.compensation)}
        />
      ) : null}
      <MoneyRow
        label="Tổng phải trả"
        value={formatMoney(settlement.payable)}
        total
      />
      <MoneyRow label="Đã thu" value={formatMoney(settlement.paid)} />
      {settlement.refunded ? (
        <MoneyRow label="Đã hoàn" value={formatMoney(settlement.refunded)} />
      ) : null}
      <MoneyRow
        label={settlement.balance < 0 ? "Còn phải hoàn" : "Còn phải thu"}
        value={formatMoney(Math.abs(settlement.balance))}
        total
      />
    </>
  );
}

/** UC-HD-08: one settlement per meal; served meals close by hand, cancelled ones close at zero. */
export function SettlementPanel({ number }: { number: string }) {
  const showToast = useToast();
  const { state, view } = useContractView(number);
  const relevant =
    view?.settlements.filter(
      (settlement) =>
        settlement.closed ||
        settlement.meal.status === MEAL_STATUS.AwaitingSettlement ||
        (settlement.meal.status === MEAL_STATUS.Cancelled &&
          settlement.balance !== 0)
    ) ?? [];
  const { pageItems, pagination } = usePagination(
    relevant,
    PAGE_SIZE.MealCards
  );
  if (!view) return null;

  return (
    <>
      {relevant.length ? null : (
        <EmptyState>Chưa có bữa nào cần quyết toán.</EmptyState>
      )}
      <div>
        <div className="l-grid l-grid-2">
          {pageItems.map((settlement) => {
            const { meal } = settlement;
            const counting = awaitsCount(state, meal.id);
            return (
              <section key={meal.id} className="card l-stack">
                <div className="l-between">
                  <h3 className="card-title card-title-flush">
                    {mealLabel(meal)}
                  </h3>
                  <StatusBadge domain="settlement" status={settlement.stage} />
                </div>
                <SettlementLines settlement={settlement} />
                {counting ? (
                  <Alert tone="wait">
                    Dụng cụ đã xuất chưa kiểm đếm, chưa quyết toán được.
                  </Alert>
                ) : null}
                {!settlement.closed && settlement.balance > 0 ? (
                  <div className="l-row justify-end">
                    <ButtonLink href="?tab=payment" size="sm">
                      Ghi thu tiền
                    </ButtonLink>
                  </div>
                ) : null}
                {!settlement.closed && settlement.balance < 0 ? (
                  <div className="l-row justify-end">
                    <RecordRefundDialog
                      contractId={view.contract.id}
                      mealId={meal.id}
                      remaining={-settlement.balance}
                    />
                  </div>
                ) : null}
                {!settlement.closed &&
                settlement.balance === 0 &&
                meal.status === MEAL_STATUS.AwaitingSettlement ? (
                  <div className="l-row justify-end">
                    <Button
                      variant="primary"
                      onClick={async () => {
                        const outcome = await closeMealSettlement(meal.id);
                        showToast(
                          outcome.ok
                            ? "Đã đóng quyết toán, bữa hoàn tất"
                            : outcome.errors[0],
                          outcome.ok ? "success" : "error"
                        );
                      }}
                    >
                      Đóng quyết toán bữa
                    </Button>
                  </div>
                ) : null}
                {settlement.closed && meal.status === MEAL_STATUS.Cancelled ? (
                  <p className="text-small text-soft">
                    Bữa đã hủy, quyết toán tự đóng khi số dư về 0.
                  </p>
                ) : null}
              </section>
            );
          })}
        </div>
        <Pagination {...pagination} label="Phân trang quyết toán" />
      </div>
    </>
  );
}
