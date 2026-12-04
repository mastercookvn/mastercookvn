import { CoinIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import type { BusinessSettings } from "@/constants/settings";
import { formatPercent } from "@/lib/format";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

export function DepositPolicyCard({
  settings,
}: {
  settings: BusinessSettings;
}) {
  return (
    <Card id={SITE_ANCHOR.policyDeposit} stack>
      <CardTitle className="card-title-flush">
        <CoinIcon size={22} /> Đặt cọc
      </CardTitle>
      <p className="text-soft">
        Cọc ít nhất {formatPercent(settings.minimumDepositRate, 0)} giá trị hợp
        đồng trong {settings.temporaryHoldHours} giờ sau khi chúng tôi nhận
        tiệc. Bạn có thể trả đến {formatPercent(settings.maximumDepositRate, 0)}
        , phần trả thêm được trừ vào lần thanh toán cuối. Hợp đồng có hiệu lực
        khi bạn đã đồng ý và đặt cọc đủ. Quá hạn mà chưa cọc, lịch tiệc bị hủy
        và tiền đã trả được hoàn lại.
      </p>
    </Card>
  );
}
