import type { ReactNode } from "react";

/**
 * First row of a workspace tab: search and filters on the left, then secondary actions (export, print)
 * and the one primary action last on the right. The tab already names the panel, so it has no heading.
 */
export function PanelToolbar({
  children,
  actions,
  hint,
}: {
  children?: ReactNode;
  actions?: ReactNode;
  hint?: string;
}) {
  return (
    <div className="panel-toolbar">
      {children ? (
        <div className="panel-toolbar-filters">{children}</div>
      ) : null}
      {actions ? <div className="panel-toolbar-actions">{actions}</div> : null}
      {hint ? <p className="panel-toolbar-hint">{hint}</p> : null}
    </div>
  );
}
