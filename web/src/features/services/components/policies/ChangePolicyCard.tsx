import { BowlIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import { BUSINESS_RULES, type BusinessSettings } from "@/constants/settings";
import { formatPercent } from "@/lib/format";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

export function ChangePolicyCard({ settings }: { settings: BusinessSettings }) {
  return (
    <Card id={SITE_ANCHOR.policyChanges} stack>
      <CardTitle className="card-title-flush">
        <BowlIcon size={22} /> Đổi món, thêm bớt bàn
      </CardTitle>
      <p className="text-soft">
        Đổi món đã chọn trước ngày tiệc ít nhất{" "}
        {settings.dishChangeDeadlineDays} ngày, không thêm món mới. Thêm hoặc
        bớt bàn trước ít nhất {settings.tableChangeDeadlineDays} ngày, bớt tối
        đa {formatPercent(settings.maximumTableReductionRate, 0)} số bàn đã đặt.
        Thêm từ {BUSINESS_RULES.extraDepositTableThreshold + 1} bàn trở lên cần
        cọc thêm {formatPercent(BUSINESS_RULES.extraDepositRate, 0)} phần tăng.
        Không đổi ngày tiệc.
      </p>
    </Card>
  );
}
