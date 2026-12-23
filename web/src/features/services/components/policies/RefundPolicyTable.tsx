import { DataTable } from "@/components/ui/DataTable";
import type { BusinessSettings } from "@/constants/settings";
import { refundPolicyRows, refundRateLabel } from "@/lib/refundPolicy";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

const depositRefund = (refundRate: number) =>
  refundRate > 0 ? `${refundRateLabel(refundRate)} tiền cọc` : "Không hoàn cọc";

export function RefundPolicyTable({
  settings,
}: {
  settings: BusinessSettings;
}) {
  const rows = [
    ["Chưa đặt cọc", "Hủy miễn phí"],
    ...refundPolicyRows(settings.depositRefundTiers).map((row) => [
      `${row.window} trước giờ tiệc`,
      depositRefund(row.refundRate),
    ]),
    ["Khách vắng mặt khi đến giờ tiệc", depositRefund(0)],
  ];

  return (
    <div
      id={SITE_ANCHOR.policyRefund}
      className="l-stack service-refund-policy"
    >
      <h3 className="text-center text-body-lg font-semibold">
        Hoàn tiền khi hủy tiệc
      </h3>
      <DataTable columns={["Thời điểm hủy", "Được hoàn"]} rows={rows} />
      <p className="text-small text-soft">
        Số tiền bạn trả thêm ngoài tiền cọc luôn được hoàn đủ. Hủy một bữa không
        ảnh hưởng các bữa khác.
      </p>
    </div>
  );
}
