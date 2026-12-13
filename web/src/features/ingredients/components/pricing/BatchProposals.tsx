"use client";

import { useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { EmptyState } from "@/components/ui/EmptyState";
import { formatDayMonthYear } from "@/lib/format";

import { formatMonth } from "../../lib/inventoryMonth";
import {
  usePriceProposalLines,
  type PriceProposalBatchView,
} from "../../lib/useInventory";
import { AffectedDishesTable } from "./AffectedDishesTable";
import { PriceProposalProgress } from "./PriceProposalProgress";
import { PriceProposalTable } from "./PriceProposalTable";

export function BatchProposals({
  batch,
  onDecided,
}: {
  batch: PriceProposalBatchView;
  onDecided: () => void;
}) {
  const { state, reload } = usePriceProposalLines(batch.id ?? "");
  const [ingredientId, setIngredientId] = useState<string | null>(null);
  const purchaseWindow = `từ ${formatDayMonthYear(new Date(batch.fromDate ?? ""))} đến trước ${formatDayMonthYear(new Date(batch.toDate ?? ""))}`;

  return (
    <ApiResourceGate
      title={`Đợt tháng ${formatMonth(batch.month ?? "")}`}
      state={state}
      onRetry={reload}
    >
      {(lines) => {
        const reviewing = lines.find(
          (line) => line.ingredientId === ingredientId
        );
        return (
          <>
            <div className="l-between">
              <div className="l-stack gap-0.5">
                <h3 className="card-title card-title-flush">
                  Đợt tháng {formatMonth(batch.month ?? "")}
                </h3>
                <p className="text-small text-soft">
                  Tính từ phiếu nhập {purchaseWindow}
                </p>
              </div>
              <PriceProposalProgress lines={lines} />
            </div>
            {lines.length === 0 ? (
              <EmptyState>
                Không nguyên liệu nào có phiếu nhập {purchaseWindow} nên giữ
                nguyên giá.
              </EmptyState>
            ) : (
              <PriceProposalTable
                lines={lines}
                reviewingIngredientId={ingredientId}
                onReviewDishes={setIngredientId}
                onDecided={() => {
                  reload();
                  onDecided();
                }}
              />
            )}
            {reviewing ? (
              <AffectedDishesTable
                key={reviewing.ingredientId}
                ingredientId={reviewing.ingredientId ?? ""}
                ingredientName={reviewing.ingredientName ?? ""}
              />
            ) : null}
          </>
        );
      }}
    </ApiResourceGate>
  );
}
