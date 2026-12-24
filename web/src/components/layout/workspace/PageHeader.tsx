import type { ReactNode } from "react";

/** Head of a record page: its name and status, one line of facts, actions on the right. List pages are named in the topbar. */
export function PageHeader({
  title,
  status,
  meta,
  aside,
}: {
  title: string;
  status?: ReactNode;
  meta?: ReactNode;
  aside?: ReactNode;
}) {
  return (
    <header className="page-title">
      <div className="page-title-text">
        <div className="page-title-name">
          <h1 className="h1-compact">{title}</h1>
          {status}
        </div>
        {meta ? <div className="page-title-meta">{meta}</div> : null}
      </div>
      {aside ? <div className="page-title-aside">{aside}</div> : null}
    </header>
  );
}
