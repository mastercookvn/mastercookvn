"use client";

import { ClockIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { useDemoState } from "@/lib/demoStore";
import type { Contract } from "@/models/contracts";

import { isAwaitingContract } from "@/features/contracts/lib/contractState";

/** Display only. The server enforces the deadline. */
export function CountdownBanner({ contract }: { contract: Contract }) {
  const active = useDemoState(
    (state) => state.depositPaid && state.contractConfirmed
  );
  const issued = useDemoState((state) => state.contractIssued);
  if (!isAwaitingContract(contract) || !issued) return null;

  if (active) {
    return (
      <Alert tone="good">
        Hợp đồng đã có hiệu lực. Lịch tiệc của bạn đã được giữ.
      </Alert>
    );
  }

  return (
    <Alert tone="wait">
      <ClockIcon size={18} />
      <span>
        Còn <span className="countdown">23 giờ 30 phút</span> để đồng ý và đặt
        cọc. Quá hạn, lịch tiệc bị hủy và tiền đã trả được hoàn lại.
      </span>
    </Alert>
  );
}
