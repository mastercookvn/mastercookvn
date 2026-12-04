"use client";

import { useState } from "react";

import { ClockIcon } from "@/components/icons";
import { isTime, maskTime, normalizeTime, stepTime } from "@/lib/format";
import { cn } from "@/lib/utils";

const ARROW_STEP_MINUTES = 15;

/**
 * 24-hour time typed as digits and shaped into "HH:mm" while typing; arrow keys
 * step by a quarter hour. A native time input follows the OS clock and may show AM/PM.
 */
export function TimeInput({
  id,
  value,
  invalid,
  describedBy,
  placeholder = "hh:mm",
  onChange,
}: {
  id: string;
  value: string;
  invalid?: boolean;
  describedBy?: string;
  placeholder?: string;
  onChange: (time: string) => void;
}) {
  // What is being typed; null shows the saved value.
  const [draft, setDraft] = useState<string | null>(null);
  const shown = draft ?? value;

  return (
    <div className={cn("time-input", invalid ? "has-error" : null)}>
      <ClockIcon size={18} className="time-input-icon" />
      <input
        id={id}
        className={cn("input", invalid ? "has-error" : null)}
        inputMode="numeric"
        autoComplete="off"
        maxLength={5}
        placeholder={placeholder}
        aria-invalid={invalid ? true : undefined}
        aria-describedby={describedBy}
        value={shown}
        onFocus={(event) => event.currentTarget.select()}
        onChange={(event) => {
          const masked = maskTime(event.target.value);
          setDraft(masked);
          if (isTime(masked)) onChange(masked);
        }}
        onBlur={() => {
          if (draft === null) return;
          onChange(normalizeTime(draft) ?? draft);
          setDraft(null);
        }}
        onKeyDown={(event) => {
          if (event.key !== "ArrowUp" && event.key !== "ArrowDown") return;
          const current = normalizeTime(shown);
          if (!current) return;
          event.preventDefault();
          setDraft(null);
          onChange(
            stepTime(
              current,
              ARROW_STEP_MINUTES,
              event.key === "ArrowUp" ? 1 : -1
            )
          );
        }}
      />
    </div>
  );
}
