"use client";

import { useState } from "react";

import { Select } from "@/components/ui/Select";

import { monthOptions, type ReportRange } from "../../lib/revenueReport";

/** Month lists rather than `<input type="month">`, which Safari shows as a free text box. */
export function ReportFilters({
  range,
  onChange,
}: {
  range: ReportRange;
  onChange: (range: ReportRange) => void;
}) {
  const [months] = useState(() => monthOptions(new Date()));

  return (
    <>
      <div className="toolbar-field">
        Từ tháng
        <Select
          aria-label="Từ tháng"
          options={months.filter(({ value }) => value <= range.toMonth)}
          value={range.fromMonth}
          onValueChange={(fromMonth) => onChange({ ...range, fromMonth })}
        />
      </div>
      <div className="toolbar-field">
        đến tháng
        <Select
          aria-label="Đến tháng"
          options={months.filter(({ value }) => value >= range.fromMonth)}
          value={range.toMonth}
          onValueChange={(toMonth) => onChange({ ...range, toMonth })}
        />
      </div>
    </>
  );
}
