"use client";

import { Select } from "./Select";

export type FilterOption<Value extends string> = {
  value: Value;
  label: string;
  count: number;
};

/** Status filter of a list; every choice shows how many rows it keeps. */
export function FilterSelect<Value extends string>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: FilterOption<Value>[];
  value: Value;
  onChange: (value: Value) => void;
}) {
  return (
    <Select
      aria-label={label}
      className="filter-select"
      options={options.map((option) => ({
        value: option.value,
        label: `${option.label} · ${option.count}`,
      }))}
      value={value}
      onValueChange={(next) => onChange(next as Value)}
    />
  );
}
