import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatMoney, formatPercent } from "@/lib/format";

import type { PriceProposal } from "../../lib/inventoryPeriod";

import { ProposalDecisionButtons } from "./ProposalDecisionButtons";

export function PriceProposalTable({
  proposals,
}: {
  proposals: PriceProposal[];
}) {
  return (
    <DataTable
      columns={[
        "Nguyên liệu",
        num("Giá hiện hành"),
        num("Giá đề xuất"),
        num("Chênh lệch"),
        "Món bị ảnh hưởng",
        "Quyết định",
      ]}
      rows={proposals.map((row, index) => {
        const change = row.current > 0 ? row.proposed / row.current - 1 : 0;
        return [
          <>
            {row.name} <span className="text-soft">/{row.unit}</span>
          </>,
          formatMoney(row.current),
          formatMoney(row.proposed),
          `${change >= 0 ? "+" : ""}${formatPercent(change)}`,
          <span key="dishes" className="text-small">
            {row.dishes}
          </span>,
          <ProposalDecisionButtons key="decision" index={index} />,
        ];
      })}
    />
  );
}
