import { Badge } from "@/components/ui/Badge";

import type { PriceProposalLineView } from "../../lib/useInventory";

export function PriceProposalProgress({
  lines,
}: {
  lines: PriceProposalLineView[];
}) {
  const done = lines.filter((line) => line.decision).length;
  return (
    <Badge tone={done === lines.length ? "good" : "wait"}>
      {done}/{lines.length} dòng đã xử lý
    </Badge>
  );
}
