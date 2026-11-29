import { DataTable } from "@/components/ui/DataTable";

const ROWS = [
  ["Chưa đặt cọc", "Hủy miễn phí"],
  ["Trước ít nhất 30 ngày", "100% tiền cọc"],
  ["Trước 15 đến 29 ngày", "50% tiền cọc"],
  ["Trước dưới 15 ngày", "Không hoàn cọc"],
  ["Khách vắng mặt khi đến giờ tiệc", "Không hoàn cọc"],
];

export function RefundPolicyTable() {
  return (
    <div className="l-stack">
      <h3 className="text-body-lg font-semibold">Hoàn tiền khi hủy tiệc</h3>
      <DataTable columns={["Thời điểm hủy", "Được hoàn"]} rows={ROWS} />
      <p className="text-small text-soft">
        Số tiền bạn trả thêm ngoài tiền cọc luôn được hoàn đủ. Hủy một bữa không
        ảnh hưởng các bữa khác.
      </p>
    </div>
  );
}
