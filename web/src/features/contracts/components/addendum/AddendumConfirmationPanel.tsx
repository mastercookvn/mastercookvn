"use client";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import { ADDENDUM_STATUS } from "@/constants/statuses";
import { formatMoney } from "@/lib/format";
import { EmptyState } from "@/components/ui/EmptyState";
import { updateDemoState, useDemoState } from "@/lib/demoStore";

import type { PendingAddendum } from "../../lib/contractRepository";
import { BeforeAfterTable } from "./BeforeAfterTable";

export function AddendumConfirmationPanel({
  addendum,
}: {
  addendum: PendingAddendum | null;
}) {
  const confirmed = useDemoState((state) => state.addendumConfirmed);
  const showToast = useToast();

  if (!addendum) {
    return <EmptyState>Không có thay đổi nào cần bạn đồng ý.</EmptyState>;
  }

  return (
    <div className="l-stack">
      <div className="l-between">
        <h3 className="text-body-lg font-semibold">Thay đổi bữa tiệc</h3>
        <StatusBadge
          domain="addendum"
          status={
            confirmed
              ? ADDENDUM_STATUS.AwaitingExtraDeposit
              : ADDENDUM_STATUS.Pending
          }
        />
      </div>
      <BeforeAfterTable addendum={addendum} firstColumn="Nội dung" />
      <div className="card l-stack max-w-[520px]">
        <MoneyRow label="Chênh lệch" value={formatMoney(addendum.difference)} />
        <MoneyRow
          label="Cần cọc thêm"
          value={formatMoney(addendum.extraDeposit)}
          total
        />
        <p className="text-small text-soft">
          Thay đổi được áp dụng sau khi bạn đồng ý và cọc thêm (nếu có). Muốn
          đổi thêm, hãy gọi cho chúng tôi.
        </p>
        {confirmed ? (
          <>
            <Alert tone="wait">
              Bạn đã đồng ý. Hãy cọc thêm để áp dụng thay đổi.
            </Alert>
            <Button
              variant="inverse"
              onClick={() =>
                showToast(
                  `Mở mã QR với số tiền ${formatMoney(addendum.extraDeposit)}`
                )
              }
            >
              Cọc thêm
            </Button>
          </>
        ) : (
          <div className="l-row">
            <Button
              variant="primary"
              onClick={() => updateDemoState({ addendumConfirmed: true })}
            >
              Đồng ý thay đổi
            </Button>
          </div>
        )}
      </div>
    </div>
  );
}
