import type { CSSProperties } from "react";

import { CheckIcon } from "@/components/icons";

export function BookingStepper({
  steps,
  current,
  reachable,
  onSelect,
}: {
  steps: string[];
  current: number;
  /** Later steps up to this one open too, once everything before them is complete. */
  reachable: number;
  onSelect: (index: number) => void;
}) {
  return (
    <ol
      className="stepper"
      style={{ "--steps": steps.length } as CSSProperties}
    >
      {steps.map((label, index) => {
        const done = index < current;
        const open = index !== current && index <= reachable;
        return (
          <li key={label}>
            <button
              type="button"
              className={`stepper-item ${done ? "is-done" : index === current ? "is-active" : ""} ${open ? "is-open" : ""}`}
              aria-current={index === current ? "step" : undefined}
              disabled={!open}
              onClick={() => onSelect(index)}
            >
              <span className="stepper-number">
                {done ? <CheckIcon size={14} /> : index + 1}
              </span>
              {label}
            </button>
          </li>
        );
      })}
    </ol>
  );
}
