import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import type { AddendumContent } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";

export function BeforeAfterTable({
  before,
  after,
}: {
  before: AddendumContent;
  after: AddendumContent;
}) {
  return (
    <DataTable
      searchable={false}
      columns={["Nội dung", num("Trước"), num("Sau")]}
      rows={[
        ["Số bàn ăn", before.servingTables, after.servingTables],
        [
          "Thực đơn",
          before.dishes.map((dish) => dish.name).join(", "),
          after.dishes.map((dish) => dish.name).join(", "),
        ],
        ["Giá trị bữa", formatMoney(before.total), formatMoney(after.total)],
      ]}
    />
  );
}
