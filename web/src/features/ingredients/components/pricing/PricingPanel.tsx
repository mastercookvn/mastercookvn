"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { Select } from "@/components/ui/Select";
import { useToast } from "@/components/ui/Toast";
import { apiErrorMessage } from "@/lib/api/error";
import { ensureCurrentPriceProposalBatch } from "@/lib/api/inventory";

import { formatMonth } from "../../lib/inventoryMonth";
import {
  usePriceProposalBatches,
  type PriceProposalBatchView,
} from "../../lib/useInventory";
import { BatchProposals } from "./BatchProposals";

const TITLE = "Đề xuất giá nguyên liệu";

export function PricingPanel() {
  const { state, reload } = usePriceProposalBatches();
  return (
    <ApiResourceGate title={TITLE} state={state} onRetry={reload}>
      {(batches) => <PricingView batches={batches} reload={reload} />}
    </ApiResourceGate>
  );
}

function PricingView({
  batches,
  reload,
}: {
  batches: PriceProposalBatchView[];
  reload: () => void;
}) {
  const showToast = useToast();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [opening, setOpening] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const selected =
    batches.find((batch) => batch.id === selectedId) ?? batches[0] ?? null;

  /** UC-KHO-04 1a: creates the missing batch once, anchored to the start of the month. */
  const openCurrent = async () => {
    setError(null);
    setOpening(true);
    try {
      const batch = await ensureCurrentPriceProposalBatch();
      setSelectedId(batch.id ?? null);
      showToast(
        `Đã mở đợt đề xuất giá tháng ${formatMonth(batch.month ?? "")}`
      );
      reload();
    } catch (failure) {
      setError(apiErrorMessage(failure));
    } finally {
      setOpening(false);
    }
  };

  return (
    <>
      <PanelHeader
        title={TITLE}
        subtitle="Giá đề xuất là bình quân trọng số các lần nhập trước đầu tháng. Giá bán món không tự đổi."
        actions={
          <>
            {batches.length > 1 && selected ? (
              <Select
                aria-label="Đợt đề xuất"
                value={selected.id ?? ""}
                options={batches.map((batch) => ({
                  value: batch.id ?? "",
                  label: `Tháng ${formatMonth(batch.month ?? "")}`,
                }))}
                onValueChange={setSelectedId}
              />
            ) : null}
            <Button disabled={opening} onClick={() => void openCurrent()}>
              Mở đợt tháng này
            </Button>
          </>
        }
      />
      {error ? <Alert tone="error">{error}</Alert> : null}
      {selected ? (
        <BatchProposals key={selected.id} batch={selected} onDecided={reload} />
      ) : (
        <EmptyState>
          Chưa có đợt đề xuất giá. Bấm “Mở đợt tháng này” nếu lịch đầu tháng
          chưa chạy.
        </EmptyState>
      )}
    </>
  );
}
