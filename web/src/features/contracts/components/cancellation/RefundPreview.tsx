import { MoneyRow } from "@/components/ui/MoneyRow";
import { formatMoney } from "@/lib/format";
import type { CancellationResult } from "@/lib/pricing";

export function RefundPreview({
  compact = false,
  result,
  paid,
}: {
  compact?: boolean;
  result: CancellationResult;
  /** Collected and allocated to this meal. */
  paid: number;
}) {
  return (
    <>
      <MoneyRow
        label={compact ? "Đã thu phân bổ" : "Bạn đã trả cho bữa này"}
        value={formatMoney(paid)}
      />
      <MoneyRow
        label={compact ? "Căn cứ cọc" : "Tiền cọc của bữa"}
        value={formatMoney(result.basis)}
      />
      <MoneyRow
        label={result.tierLabel}
        value={formatMoney(result.basis * result.rate)}
      />
      <MoneyRow
        label={compact ? "Trả trước vượt" : "Tiền trả thêm, hoàn đủ"}
        value={formatMoney(result.prepaidExcess)}
      />
      <MoneyRow
        label={compact ? "Phải hoàn" : "Bạn được hoàn"}
        value={formatMoney(result.refund)}
        total
      />
      <MoneyRow
        label={compact ? "Giữ lại" : "Không được hoàn"}
        value={formatMoney(result.retained)}
      />
    </>
  );
}
