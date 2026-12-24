import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { num } from "@/components/ui/tableColumns";
import { PAYMENT_METHOD_LABEL } from "@/constants/payment";
import { PAYMENT_KIND, PAYMENT_STATUS } from "@/constants/statuses";
import { formatInstant } from "@/lib/backend/rules";
import type { Meal, PaymentTransaction } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";

import { mealLabel, PURPOSE_LABEL } from "../../lib/contractView";

export function TransactionTable({
  transactions,
  meals,
  now,
}: {
  transactions: PaymentTransaction[];
  meals: Meal[];
  now: number | null;
}) {
  const mealName = (id: string) => {
    const meal = meals.find((item) => item.id === id);
    return meal ? mealLabel(meal) : "Bữa";
  };

  return (
    <DataTable
      label="Giao dịch thu và hoàn"
      emptyText="Chưa có giao dịch nào."
      columns={[
        "Thời điểm",
        "Khoản",
        num("Số tiền"),
        "Phân bổ theo bữa",
        "Trạng thái",
      ]}
      rows={[...transactions].reverse().map((transaction) => {
        const expired =
          transaction.status === PAYMENT_STATUS.Pending &&
          transaction.expiresAt !== null &&
          now !== null &&
          Date.parse(transaction.expiresAt) <= now;
        return [
          formatInstant(transaction.occurredAt ?? transaction.createdAt),
          <span key="purpose" className="cell-stack">
            {PURPOSE_LABEL[transaction.purpose]}
            <small>
              {[PAYMENT_METHOD_LABEL[transaction.method], transaction.reference]
                .filter(Boolean)
                .join(" · ")}
            </small>
          </span>,
          `${transaction.kind === PAYMENT_KIND.Refund ? "−" : ""}${formatMoney(transaction.amount)}`,
          <small key="allocations" className="text-soft">
            {transaction.allocations
              .map(
                (allocation) =>
                  `${mealName(allocation.mealId)}: ${formatMoney(allocation.amount)}`
              )
              .join("; ")}
          </small>,
          expired ? (
            <Badge key="status" tone="neutral">
              Mã QR hết hạn
            </Badge>
          ) : (
            <StatusBadge
              key="status"
              domain="payment"
              status={transaction.status}
            />
          ),
        ];
      })}
    />
  );
}
