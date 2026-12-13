import { Badge } from "@/components/ui/Badge";
import { StatusBadge } from "@/components/ui/StatusBadge";

import type { InventoryPeriodView } from "../../lib/useInventory";

/** The domain model has no DRAFT status: a period without status is still being counted. */
export function PeriodStatusBadge({
  period,
}: {
  period: InventoryPeriodView | null;
}) {
  if (period?.status) {
    return <StatusBadge domain="inventoryPeriod" status={period.status} />;
  }
  return <Badge tone="neutral">{period ? "Nháp" : "Chưa có kỳ"}</Badge>;
}
