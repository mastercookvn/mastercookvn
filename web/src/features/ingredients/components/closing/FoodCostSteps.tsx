import Link from "next/link";
import type { ReactNode } from "react";

import { CheckIcon } from "@/components/icons";
import { ROUTES } from "@/constants/routes";
import {
  INVENTORY_PERIOD_STATUS,
  type InventoryPeriodStatus,
} from "@/constants/statuses";

const stepOf = (status: InventoryPeriodStatus | undefined) => {
  if (status === INVENTORY_PERIOD_STATUS.Closed) return 2;
  return status === INVENTORY_PERIOD_STATUS.AwaitingClose ? 1 : 0;
};

/** Where the month stands between counting stock and choosing the target. */
export function FoodCostSteps({
  month,
  status,
  canCount,
}: {
  month: string;
  status: InventoryPeriodStatus | undefined;
  canCount: boolean;
}) {
  const current = stepOf(status);
  const steps: { title: string; note: ReactNode }[] = [
    {
      title: "Nhập hàng, kiểm kê",
      note:
        current > 0 ? (
          "Thủ kho đã nộp"
        ) : canCount ? (
          <Link
            href={`${ROUTES.workspaceIngredients}?tab=stocktake&month=${month}`}
          >
            Mở kiểm kê của tháng
          </Link>
        ) : (
          "Chờ thủ kho nộp kiểm kê"
        ),
    },
    {
      title: "Chốt kỳ",
      note: current > 1 ? "Đã có food cost thực tế" : "Tính food cost thực tế",
    },
    {
      title: "Chọn mục tiêu",
      note: "Dùng để gợi ý giá món",
    },
  ];

  return (
    <ol className="food-cost-steps" aria-label="Các bước food cost của tháng">
      {steps.map(({ title, note }, index) => (
        <li
          key={title}
          className={index < current ? "is-done" : undefined}
          aria-current={index === current ? "step" : undefined}
        >
          <span className="food-cost-step-mark">
            {index < current ? <CheckIcon size={14} /> : index + 1}
          </span>
          <div>
            <b>{title}</b>
            <small>{note}</small>
          </div>
        </li>
      ))}
    </ol>
  );
}
