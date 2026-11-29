import { PotIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";

export function EquipmentPolicyCard() {
  return (
    <Card stack>
      <CardTitle className="card-title-flush">
        <PotIcon size={22} /> Dụng cụ và bồi thường
      </CardTitle>
      <p className="text-soft">
        Chúng tôi mang bàn ghế, bát đũa, ly, nồi lẩu theo số khách. Sau tiệc,
        nhân viên kiểm lại dụng cụ. Đồ hư hoặc mất do phía khách được tính theo
        giá ghi trong hợp đồng.
      </p>
    </Card>
  );
}
