"use client";

import type { ReportRange } from "../../lib/revenueReport";

export function ReportFilters({
  range,
  onChange,
}: {
  range: ReportRange;
  onChange: (range: ReportRange) => void;
}) {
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
    </>
  );
}
