"use client";

import { useState } from "react";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { useToast } from "@/components/ui/Toast";
import {
  PRICE_PROPOSAL_DECISION,
  PRICE_PROPOSAL_DECISION_LABEL,
  type PriceProposalDecision,
} from "@/constants/priceProposal";
import { newIdempotencyKey } from "@/lib/api/client";
import { ApiError, apiErrorMessage } from "@/lib/api/error";
import { decidePriceProposal } from "@/lib/api/inventory";
import { formatMoney, formatNumber } from "@/lib/format";
import { parseAmountText } from "@/lib/validation";

import type { PriceProposalLineView } from "../../lib/useInventory";

export function ProposalDecisionButtons({
  line,
  onDecided,
}: {
  line: PriceProposalLineView;
  onDecided: () => void;
}) {
  const showToast = useToast();
  const [idempotencyKey, setIdempotencyKey] = useState(newIdempotencyKey);
  const [adjusting, setAdjusting] = useState(false);
  const [price, setPrice] = useState(formatNumber(line.proposedPrice ?? 0));
  const [busy, setBusy] = useState(false);

  if (line.decision) {
    return (
      <Badge
        tone={
          line.decision === PRICE_PROPOSAL_DECISION.Skipped ? "neutral" : "good"
        }
      >
        {PRICE_PROPOSAL_DECISION_LABEL[line.decision]}
        {line.decision === PRICE_PROPOSAL_DECISION.Skipped
          ? ""
          : ` · ${formatMoney(line.selectedPrice ?? 0)}`}
      </Badge>
    );
  }

  const decide = async (decision: PriceProposalDecision) => {
    setBusy(true);
    try {
      await decidePriceProposal(line.id ?? "", idempotencyKey, {
        decision,
        selectedPrice:
          decision === PRICE_PROPOSAL_DECISION.Adjusted
            ? parseAmountText(price)
            : undefined,
      });
      showToast(
        decision === PRICE_PROPOSAL_DECISION.Skipped
          ? `Giữ giá ${line.ingredientName}`
          : `Đã cập nhật giá hiện hành ${line.ingredientName}. Giá bán món không tự đổi.`
      );
      onDecided();
    } catch (error) {
      if (error instanceof ApiError && error.status < 500) {
        setIdempotencyKey(newIdempotencyKey());
      }
      showToast(apiErrorMessage(error), "error");
    } finally {
      setBusy(false);
    }
  };

  if (adjusting) {
    return (
      <div className="l-row flex-nowrap gap-1">
        <input
          inputMode="numeric"
          className="input-cell"
          aria-label={`Giá chỉnh cho ${line.ingredientName}`}
          value={price}
          onChange={(event) =>
            setPrice(formatNumber(parseAmountText(event.target.value)))
          }
        />
        <Button
          size="sm"
          variant="primary"
          disabled={busy || price.trim() === ""}
          onClick={() => void decide(PRICE_PROPOSAL_DECISION.Adjusted)}
        >
          Lưu
        </Button>
        <Button size="sm" disabled={busy} onClick={() => setAdjusting(false)}>
          Hủy
        </Button>
      </div>
    );
  }

  return (
    <div className="l-row flex-nowrap gap-1">
      <Button
        size="sm"
        variant="primary"
        disabled={busy}
        onClick={() => void decide(PRICE_PROPOSAL_DECISION.Accepted)}
      >
        Chấp nhận
      </Button>
      <Button size="sm" disabled={busy} onClick={() => setAdjusting(true)}>
        Chỉnh
      </Button>
      <Button
        size="sm"
        disabled={busy}
        onClick={() => void decide(PRICE_PROPOSAL_DECISION.Skipped)}
      >
        Bỏ qua
      </Button>
    </div>
  );
}
