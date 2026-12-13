"use client";

import { Dialog } from "@/components/ui/Dialog";

import { formatMonth } from "../../lib/inventoryMonth";

export function ClosePeriodDialog({
  month,
  open,
  onOpenChange,
  onConfirm,
}: {
  month: string;
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onConfirm: () => void;
}) {
  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Chốt kỳ ${formatMonth(month)}`}
      confirmLabel="Chốt kỳ"
      onConfirm={onConfirm}
    >
      <p className="text-soft">
        Hệ thống tính đơn giá tồn bình quân, chi phí tiêu thụ và food cost, rồi
        khóa phiếu nhập và kiểm kê của tháng. Tháng trước phải đã chốt và mọi
        bữa trong tháng phải phục vụ xong. Sửa sau chốt phải mở lại kỳ.
      </p>
    </Dialog>
  );
}
