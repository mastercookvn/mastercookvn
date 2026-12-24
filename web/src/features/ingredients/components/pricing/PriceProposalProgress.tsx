import { Badge } from "@/components/ui/Badge";

import type { PriceProposalLineView } from "../../lib/useInventory";

export function PriceProposalProgress({
  lines,
}: {
  lines: PriceProposalLineView[];
}) {
  const done = lines.every((line) => line.decision);
  return (
    <Badge tone={done ? "good" : "wait"}>
      {done ? "Đã xử lý hết" : "Chưa xử lý hết"}
    </Badge>
  );
}
