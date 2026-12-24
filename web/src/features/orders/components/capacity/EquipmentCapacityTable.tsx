import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import type { EquipmentCapacityRow } from "@/lib/backend/capacity";
import { formatNumber } from "@/lib/format";

export function EquipmentCapacityTable({
  rows,
}: {
  rows: EquipmentCapacityRow[];
}) {
  return (
    <DataTable
      columns={[
        "Dụng cụ",
        num("Cần"),
        num("Dùng được"),
        num("Đã giữ chồng giờ"),
        num("Còn lại"),
        "Kết quả",
      ]}
      rows={rows.map((row) => [
        row.name,
        formatNumber(row.needed),
        formatNumber(row.usable),
        formatNumber(row.held),
        formatNumber(row.available),
        row.shortage > 0 ? (
          <Badge key="result" tone="error">
            Thiếu {row.shortage}
          </Badge>
        ) : row.belowMinimum ? (
          <Badge key="result" tone="wait">
            Đủ, dưới tối thiểu
          </Badge>
        ) : (
          <Badge key="result" tone="good">
            Đủ
          </Badge>
        ),
      ])}
    />
  );
}
