import { CoinIcon } from "@/components/icons";
import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";

export function DepositPolicyCard() {
  return (
    <Card stack>
      <CardTitle className="card-title-flush">
        <CoinIcon size={22} /> Đặt cọc
      </CardTitle>
      <p className="text-soft">
        Cọc ít nhất 50% giá trị hợp đồng trong 24 giờ sau khi chúng tôi nhận
        tiệc. Bạn có thể trả nhiều hơn, phần trả thêm được trừ vào lần thanh
        toán cuối. Hợp đồng có hiệu lực khi bạn đã đồng ý và đặt cọc đủ. Quá hạn
        mà chưa cọc, lịch tiệc bị hủy và tiền đã trả được hoàn lại.
      </p>
    </Card>
  );
}
