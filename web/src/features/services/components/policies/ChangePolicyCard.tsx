import { BowlIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";

export function ChangePolicyCard() {
  return (
    <Card stack>
      <CardTitle className="card-title-flush">
        <BowlIcon size={22} /> Đổi món, thêm bớt bàn
      </CardTitle>
      <p className="text-soft">
        Đổi món đã chọn trước ngày tiệc ít nhất 5 ngày, không thêm món mới. Thêm
        hoặc bớt bàn trước ít nhất 3 ngày, bớt tối đa 15% số bàn đã đặt. Thêm từ
        4 bàn trở lên cần cọc thêm 50% phần tăng. Không đổi ngày tiệc.
      </p>
    </Card>
  );
}
