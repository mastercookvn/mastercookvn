import type { ReactNode } from "react";

export function StatTile({
  value,
  label,
  hint,
}: {
  /** Absent shows a dash. */
  value?: ReactNode;
  label: string;
  /** Small grey line under the value, such as why there is none. */
  hint?: string;
}) {
  return (
    <div className="stat-tile">
      <span>{label}</span>
      <b>{value ?? "—"}</b>
      {hint ? <small>{hint}</small> : null}
    </div>
  );
}
