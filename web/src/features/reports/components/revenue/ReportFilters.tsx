"use client";

import { Select } from "@/components/ui/Select";
import { useDemoState } from "@/lib/demoStore";

import type { ReportRange } from "../../lib/revenueReport";

const ALL_EVENTS = "all";

export function ReportFilters({
  range,
  onChange,
}: {
  range: ReportRange;
  onChange: (range: ReportRange) => void;
}) {
  const meals = useDemoState((state) => state.meals);
  const eventTypes = [
    ...new Set(meals.map((meal) => meal.eventType).filter(Boolean)),
  ];
  const setMonth = (patch: Partial<ReportRange>) => {
    const next = { ...range, ...patch };
    if (next.fromMonth && next.toMonth && next.fromMonth <= next.toMonth) {
      onChange(next);
    }
  };

  return (
    <>
      <label className="toolbar-field">
        Từ tháng
        <input
          type="month"
          className="input"
          defaultValue={range.fromMonth}
          max={range.toMonth}
          onChange={(event) => setMonth({ fromMonth: event.target.value })}
        />
      </label>
      <label className="toolbar-field">
        đến tháng
        <input
          type="month"
          className="input"
          defaultValue={range.toMonth}
          min={range.fromMonth}
          onChange={(event) => setMonth({ toMonth: event.target.value })}
        />
      </label>
      <Select
        aria-label="Loại tiệc"
        className="filter-select"
        options={[
          { value: ALL_EVENTS, label: "Tất cả loại tiệc" },
          ...eventTypes.map((value) => ({ value, label: value })),
        ]}
        value={range.eventType ?? ALL_EVENTS}
        onValueChange={(value) =>
          onChange({
            ...range,
            eventType: value === ALL_EVENTS ? undefined : value,
          })
        }
      />
    </>
  );
}
