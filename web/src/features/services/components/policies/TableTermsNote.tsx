import { Alert } from "@/components/ui/Alert";
import { servingStaffNeeded } from "@/lib/pricing";

export function TableTermsNote() {
  return (
    <Alert tone="info">
      Giá món tính theo số bàn ăn. Nếu khách ngồi theo nhiều lượt, bạn chỉ cần
      bày ít bàn hơn. Ví dụ 30 bàn ăn chia 3 lượt chỉ cần bày 10 bàn và khoảng{" "}
      {servingStaffNeeded(10)} nhân viên phục vụ.
    </Alert>
  );
}
