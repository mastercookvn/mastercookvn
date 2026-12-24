import { unitName } from "@/constants/inventory";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatMoney, formatPercent } from "@/lib/format";

import type { PriceProposalLineView } from "../../lib/useInventory";
import { PriceProposalProgress } from "./PriceProposalProgress";
import { ProposalDecisionButtons } from "./ProposalDecisionButtons";

export function PriceProposalTable({
  lines,
  reviewingIngredientId,
  onReviewDishes,
  onDecided,
}: {
  lines: PriceProposalLineView[];
  reviewingIngredientId: string | null;
  onReviewDishes: (ingredientId: string) => void;
  onDecided: () => void;
}) {
  return (
    <DataTable
      searchPlaceholder="Tìm theo tên nguyên liệu"
      filters={<PriceProposalProgress lines={lines} />}
      columns={[
        "Nguyên liệu",
        num("Giá hiện hành"),
        num("Giá đề xuất"),
        num("Chênh lệch"),
        "Món bị ảnh hưởng",
        "Quyết định",
      ]}
      rows={lines.map((line) => {
        const previous = line.previousPrice ?? 0;
        const proposed = line.proposedPrice ?? 0;
        const change = previous > 0 ? proposed / previous - 1 : 0;
        return [
          <>
            {line.ingredientName}{" "}
            <span className="text-soft"> / {unitName(line.standardUnit)}</span>
          </>,
          formatMoney(previous),
          formatMoney(proposed),
          `${change >= 0 ? "+" : ""}${formatPercent(change)}`,
          <Button
            key="dishes"
            size="sm"
            variant="text"
            disabled={line.ingredientId === reviewingIngredientId}
            onClick={() => onReviewDishes(line.ingredientId ?? "")}
          >
            Xem món
          </Button>,
          <ProposalDecisionButtons
            key="decision"
            line={line}
            onDecided={onDecided}
          />,
        ];
      })}
    />
  );
}
