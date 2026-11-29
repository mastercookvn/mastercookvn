import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";

export function ContractTerms() {
  return (
    <Card stack>
      <CardTitle className="card-title-flush">Điều khoản chính</CardTitle>
      <ul className="text-small text-soft list-disc pl-[18px]">
        <li>
          Đổi món trước ít nhất 5 ngày, thêm bớt bàn trước ít nhất 3 ngày. Không
          đổi ngày tiệc.
        </li>
        <li>
          Hủy trước ít nhất 30 ngày được hoàn 100% tiền cọc, trước 15 đến 29
          ngày hoàn 50%, trước dưới 15 ngày không hoàn cọc.
        </li>
        <li>Dụng cụ hư hoặc mất được tính theo giá ghi trong hợp đồng.</li>
        <li>Bạn chuẩn bị địa điểm, điện và nước như đã trao đổi.</li>
      </ul>
    </Card>
  );
}
