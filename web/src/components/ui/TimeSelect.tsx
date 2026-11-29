"use client";

import { Select } from "@/components/ui/Select";

const MINUTES_PER_DAY = 24 * 60;
const TIME_STEP_MINUTES = 15;

/** 24-hour slots; a native time input follows the OS clock and may show AM/PM. */
const TIME_OPTIONS = Array.from(
  { length: MINUTES_PER_DAY / TIME_STEP_MINUTES },
  (_, index) => {
    const minutes = index * TIME_STEP_MINUTES;
    return `${String(Math.floor(minutes / 60)).padStart(2, "0")}:${String(minutes % 60).padStart(2, "0")}`;
  }
);

export function TimeSelect({
  id,
  value,
  onChange,
  "aria-label": ariaLabel,
}: {
  id: string;
  value: string;
  onChange: (time: string) => void;
  "aria-label"?: string;
}) {
  return (
    <Select
      id={id}
      aria-label={ariaLabel}
      options={
        TIME_OPTIONS.includes(value)
          ? TIME_OPTIONS
          : [...TIME_OPTIONS, value].sort()
      }
      value={value}
      onValueChange={onChange}
    />
  );
}
