"use client";

import { Select } from "./Select";

export type FilterOption<Value extends string> = {
  value: Value;
  label: string;
};

/** Status filter of a list. */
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
      options={options}
      value={value}
      onValueChange={(next) => onChange(next as Value)}
    />
  );
}
