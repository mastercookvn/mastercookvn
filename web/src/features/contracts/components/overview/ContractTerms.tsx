import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import type { BusinessSettings } from "@/constants/settings";
import { refundPolicyRows, refundRateLabel } from "@/lib/refundPolicy";

/** Main terms as this contract was issued, not the current settings. */
export function ContractTerms({ terms }: { terms: BusinessSettings }) {
  const refunds = refundPolicyRows(terms.depositRefundTiers)
    .map((row) =>
      row.refundRate > 0
        ? `${row.window.toLowerCase()} hoàn ${refundRateLabel(row.refundRate)} tiền cọc`
        : `${row.window.toLowerCase()} không hoàn cọc`
    )
    .join(", ");
  return (
    <Card stack>
      <CardTitle className="card-title-flush">Điều khoản chính</CardTitle>
      <ul className="text-small text-soft list-disc pl-[18px]">
        <li>
          Đổi món trước ít nhất {terms.dishChangeDeadlineDays} ngày, thêm bớt
          bàn trước ít nhất {terms.tableChangeDeadlineDays} ngày. Không đổi ngày
          tiệc.
        </li>
        <li>Hủy tiệc: {refunds}. Vắng mặt khi đến giờ tiệc không hoàn cọc.</li>
        <li>Dụng cụ hư hoặc mất được tính theo giá ghi trong hợp đồng.</li>
        <li>Bạn chuẩn bị địa điểm, điện và nước như đã trao đổi.</li>
      </ul>
    </Card>
  );
}
