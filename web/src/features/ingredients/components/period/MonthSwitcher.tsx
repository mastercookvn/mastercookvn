"use client";

import { ChevronIcon, ChevronLeftIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { useQueryParam } from "@/hooks/useQueryParam";
import { useToday } from "@/hooks/useToday";

import {
  formatMonth,
  isMonth,
  monthOf,
  shiftMonth,
} from "../../lib/inventoryMonth";

const MONTH_PARAM = "month";

/** The inventory month in `?month=` (shared by Kiểm kê and Chốt kỳ); the current month by default. Null while prerendering. */
export function useInventoryMonth() {
  const today = useToday();
  const [param, setParam] = useQueryParam(MONTH_PARAM);
  const month = isMonth(param) ? param : today ? monthOf(today) : null;
  return [month, setParam] as const;
}

export function MonthSwitcher({
  month,
  onChange,
}: {
  month: string;
  onChange: (month: string) => void;
}) {
  return (
    <div className="l-row flex-nowrap gap-1" role="group" aria-label="Tháng">
      <Button
        size="sm"
        variant="text"
        aria-label="Tháng trước"
        onClick={() => onChange(shiftMonth(month, -1))}
      >
        <ChevronLeftIcon size={16} />
      </Button>
      <span className="font-semibold tabular-nums">
        Tháng {formatMonth(month)}
      </span>
      <Button
        size="sm"
        variant="text"
        aria-label="Tháng sau"
        onClick={() => onChange(shiftMonth(month, 1))}
      >
        <ChevronIcon size={16} />
      </Button>
    </div>
  );
}
