import { RefundIcon } from "@/components/icons";
import { EmptyState } from "@/components/ui/EmptyState";
import { formatMoney } from "@/lib/format";
import type { CancellationResult } from "@/lib/pricing";
import type { Meal } from "@/models/contracts";

export function CancelledState({
  meal,
  result,
}: {
  meal: Meal;
  result: CancellationResult;
}) {
  return (
    <EmptyState>
      <RefundIcon size={44} />
      <h3 className="text-body-lg font-semibold">Đã hủy bữa {meal.date}</h3>
      <p className="text-soft">
        Chúng tôi sẽ hoàn lại {formatMoney(result.refund)} cho bạn.
      </p>
    </EmptyState>
  );
}
