import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { STAFF_POSITION_LABEL } from "@/constants/staffing";
import type { StaffCapacityRow } from "@/lib/backend/capacity";

export function StaffCapacityTable({ rows }: { rows: StaffCapacityRow[] }) {
  return (
    <DataTable
      columns={[
        "Vị trí",
        num("Gợi ý"),
        num("Kế hoạch"),
        num("Còn trống"),
        "Kết quả",
      ]}
      rows={rows.map((row) => [
        STAFF_POSITION_LABEL[row.position],
        row.suggested,
        row.planned,
        row.available,
        row.shortage > 0 ? (
          <Badge key="result" tone="error">
            Thiếu {row.shortage}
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
