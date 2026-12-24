"use client";

import { useState } from "react";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { Alert } from "@/components/ui/Alert";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { CONTRACT_STATUS } from "@/constants/statuses";
import { useQueryParam } from "@/hooks/useQueryParam";
import { formatInstant } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import type { ContractView } from "../../lib/contractView";

import { ConfirmContractDialog } from "./ConfirmContractDialog";
import { ContractTerms } from "./ContractTerms";
import { MealSummaryCard } from "./MealSummaryCard";

export function CustomerOverview({ view }: { view: ContractView }) {
  const [, setTab] = useQueryParam("tab");
  const [dialogOpen, setDialogOpen] = useState(false);
  const awaiting =
    view.contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit;

  const { offset, pageItems, pagination } = usePagination(
    view.meals,
    PAGE_SIZE.MealCards
  );

  return (
    <div className="l-grid l-grid-main items-start">
      <div>
        <div className="l-stack gap-4">
          {pageItems.map((meal, index) => (
            <MealSummaryCard key={meal.id} meal={meal} index={offset + index} />
          ))}
        </div>
        <Pagination {...pagination} label="Phân trang bữa tiệc" />
      </div>
      <aside className="l-stack sticky-side gap-4">
        {awaiting ? (
          <section className="card l-stack">
            <h3 className="card-title card-title-flush">
              Để hợp đồng có hiệu lực
            </h3>
            <div className="l-between">
              {view.confirmation ? (
                <Badge tone="good">
                  Đã đồng ý lúc {formatInstant(view.confirmation.signedAt)}
                </Badge>
              ) : (
                <>
                  <Badge tone="wait">Chưa đồng ý</Badge>
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => setDialogOpen(true)}
                  >
                    Đồng ý hợp đồng
                  </Button>
                </>
              )}
            </div>
            <div className="l-between">
              {view.paid >= view.required ? (
                <Badge tone="good">Đã đặt cọc</Badge>
              ) : (
                <>
                  <Badge tone="wait">Chưa đặt cọc</Badge>
                  <Button
                    variant="inverse"
                    size="sm"
                    onClick={() => setTab("payment")}
                  >
                    Đặt cọc
                  </Button>
                </>
              )}
            </div>
            <p className="text-small text-soft">
              Làm việc nào trước cũng được. Bạn cũng có thể ký hợp đồng giấy tại
              quầy của chúng tôi.
            </p>
          </section>
        ) : null}
        <section className="card l-stack">
          <MoneyRow
            label="Tổng hợp đồng"
            value={formatMoney(view.value)}
            total
          />
          <MoneyRow label="Đã trả" value={formatMoney(view.paid)} />
          {view.refunded ? (
            <MoneyRow label="Đã hoàn" value={formatMoney(view.refunded)} />
          ) : null}
        </section>
        <ContractTerms terms={view.terms} />
        {view.contract.status === CONTRACT_STATUS.Expired ? (
          <Alert tone="error">
            Hợp đồng đã hết hạn vì chưa đủ điều kiện đúng hạn. Tiền đã trả (nếu
            có) sẽ được hoàn lại.
          </Alert>
        ) : null}
      </aside>
      <ConfirmContractDialog
        contract={view.contract}
        order={view.order}
        open={dialogOpen}
        onOpenChange={setDialogOpen}
      />
    </div>
  );
}
