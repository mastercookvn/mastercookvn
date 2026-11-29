import type { MealPrice } from "@/lib/backend/types";
import { formatMoney, formatPercent } from "@/lib/format";

import { MoneyRow } from "./MoneyRow";

export function MealPriceBreakdown({ price }: { price: MealPrice }) {
  return (
    <>
      <MoneyRow label="Tiền món" value={formatMoney(price.dishAmount)} />
      <MoneyRow label="Dịch vụ" value={formatMoney(price.serviceAmount)} />
      {price.deliveryFee ? (
        <MoneyRow
          label="Phí vận chuyển"
          value={formatMoney(price.deliveryFee)}
        />
      ) : null}
      {price.surcharge ? (
        <MoneyRow label="Phụ thu" value={formatMoney(price.surcharge)} />
      ) : null}
      <MoneyRow
        label={`Thuế ${formatPercent(price.taxRate, 0)}`}
        value={formatMoney(Math.round(price.taxAmount))}
      />
      {price.roundingDifference ? (
        <MoneyRow
          label="Làm tròn"
          value={formatMoney(Math.round(price.roundingDifference))}
        />
      ) : null}
      <MoneyRow label="Tổng bữa" value={formatMoney(price.total)} total />
    </>
  );
}
