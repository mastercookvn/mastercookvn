import type { RefundTier } from "@/constants/settings";

import { formatPercent } from "./format";

export type RefundPolicyRow = {
  /** When the cancellation request is recorded, counted back from the meal start. */
  window: string;
  refundRate: number;
};

/** TS14 as readable rows, longest notice first. */
export function refundPolicyRows(
  tiers: readonly RefundTier[]
): RefundPolicyRow[] {
  const sorted = [...tiers].sort(
    (first, second) => second.minimumDays - first.minimumDays
  );
  return sorted.map((tier, index) => {
    const upper = sorted[index - 1]?.minimumDays;
    if (upper === undefined) {
      return {
        window:
          tier.minimumDays > 0
            ? `Còn ít nhất ${tier.minimumDays} ngày`
            : "Mọi thời điểm trước giờ bắt đầu",
        refundRate: tier.refundRate,
      };
    }
    return {
      window:
        tier.minimumDays > 0
          ? `Còn từ ${tier.minimumDays} đến dưới ${upper} ngày`
          : `Còn dưới ${upper} ngày`,
      refundRate: tier.refundRate,
    };
  });
}

export const refundRateLabel = (refundRate: number) =>
  refundRate <= 0
    ? "Không hoàn"
    : formatPercent(refundRate, Number.isInteger(refundRate * 100) ? 0 : 1);
