import type { ReactNode } from "react";

/** Heading of a second block inside a workspace tab; the first block uses the PanelToolbar. */
export function PanelHeader({
  title,
  subtitle,
  actions,
}: {
  title: string;
  subtitle?: string;
  actions?: ReactNode;
}) {
  return (
    <div className="section-head">
      <div className="l-stack gap-0.5">
        <h2 className="section-title">{title}</h2>
        {subtitle ? <p className="section-description">{subtitle}</p> : null}
      </div>
      {actions ? <div className="section-actions">{actions}</div> : null}
    </div>
  );
}
