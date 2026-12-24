"use client";

import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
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
    <section className="card l-grid l-grid-3 p-3">
      <TextField
        id="report-from"
        label="Từ tháng"
        type="month"
        defaultValue={range.fromMonth}
        onChange={(event) => setMonth({ fromMonth: event.target.value })}
      />
      <TextField
        id="report-to"
        label="Đến tháng"
        type="month"
        defaultValue={range.toMonth}
        onChange={(event) => setMonth({ toMonth: event.target.value })}
      />
      <SelectField
        id="report-event"
        label="Loại tiệc"
        options={[
          { value: ALL_EVENTS, label: "Tất cả" },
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
    </section>
  );
}
