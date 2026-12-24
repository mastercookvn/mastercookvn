import { unitName } from "@/constants/inventory";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { formatDecimal, formatMoney } from "@/lib/format";

import { isKnown, type InventoryLineView } from "../../lib/useInventory";

const UNKNOWN = "Chưa có";

const money = (value: number | undefined) =>
  isKnown(value) ? formatMoney(value) : UNKNOWN;

/** BR06: average price, closing value and consumption are filled in when the period closes. */
export function PeriodValuationTable({
  lines,
  totalConsumption,
}: {
  lines: InventoryLineView[];
  totalConsumption: number | undefined;
}) {
  return (
    <DataTable
      label="Giá trị nguyên liệu trong kỳ"
      searchPlaceholder="Tìm theo tên nguyên liệu"
      columns={[
        "Nguyên liệu",
        num("Giá trị đầu"),
        num("Giá trị nhập"),
        num("Đơn giá tồn"),
        num("Lượng cuối"),
        num("Giá trị cuối"),
        num("Tiêu thụ"),
      ]}
      rows={lines.map((line) => [
        line.ingredientName ?? "",
        money(line.openingValue),
        formatMoney(line.purchasedValue ?? 0),
        money(line.averageUnitPrice),
        isKnown(line.actualClosingQuantity)
          ? `${formatDecimal(line.actualClosingQuantity)} ${unitName(line.standardUnit)}`
          : "Chưa đếm",
        money(line.closingValue),
        money(line.consumptionCost),
      ])}
      foot={
        <>
          <td colSpan={6}>Tổng chi phí tiêu thụ</td>
          <td className="is-num">{money(totalConsumption)}</td>
        </>
      }
    />
  );
}
