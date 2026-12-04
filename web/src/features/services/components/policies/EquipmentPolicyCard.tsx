import { PotIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import type { BusinessSettings } from "@/constants/settings";
import { formatPercent } from "@/lib/format";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

export function EquipmentPolicyCard({
  settings,
}: {
  settings: BusinessSettings;
}) {
  return (
    <Card id={SITE_ANCHOR.policyEquipment} stack>
      <CardTitle className="card-title-flush">
        <PotIcon size={22} /> Dụng cụ và bồi thường
      </CardTitle>
      <p className="text-soft">
        Chúng tôi mang bàn ghế, bát đũa, ly, nồi lẩu theo số khách. Sau tiệc,
        nhân viên kiểm lại dụng cụ. Đồ hư hoặc mất do phía khách được tính theo
        giá ghi trong hợp đồng; hư và mất không quá{" "}
        {formatPercent(settings.compensationExemptLossRate)} số dụng cụ mang đến
        được miễn bồi thường.
      </p>
    </Card>
  );
}
