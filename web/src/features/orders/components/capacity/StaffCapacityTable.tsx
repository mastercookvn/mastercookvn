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
        num("Nhu cầu bữa"),
        num("Bữa khác chồng giờ"),
        num("Đang làm"),
        "Kết quả",
      ]}
      rows={rows.map((row) => [
        STAFF_POSITION_LABEL[row.position],
        row.needed,
        row.held,
        row.active,
        row.short ? (
          <Badge key="result" tone="error">
            Thiếu {row.needed - Math.max(row.active - row.held, 0)}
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
