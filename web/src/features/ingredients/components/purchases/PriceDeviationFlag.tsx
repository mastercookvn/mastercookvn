import { Badge } from "@/components/ui/Badge";
import { formatPercent } from "@/lib/format";

/** UC-KHO-01 step 4: display only, the purchase still saves. */
export function PriceDeviationFlag({
  price,
  current,
}: {
  price: number;
  current: number;
}) {
  if (price === current) return null;
  return (
    <Badge tone="wait">
      {current > 0 ? `Lệch ${formatPercent(price / current - 1)}` : "Lệch giá"}
    </Badge>
  );
}
