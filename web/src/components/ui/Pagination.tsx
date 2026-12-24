import type { MouseEvent } from "react";

import { Button } from "./Button";

export function Pagination({
  page,
  pageSize,
  total,
  onPageChange,
  label = "Phân trang",
  problems = [],
}: {
  page: number;
  pageSize: number;
  total: number;
  onPageChange: (page: number) => void;
  label?: string;
  /** Positions of the records to correct, so a mistake on another page is not lost. */
  problems?: number[];
}) {
  const pageCount = Math.ceil(total / pageSize);
  if (pageCount <= 1) return null;

  const problemPages = [
    ...new Set(problems.map((position) => Math.floor(position / pageSize))),
  ].filter((problemPage) => problemPage !== page);

  const turnTo = (next: number, event: MouseEvent<HTMLButtonElement>) => {
    onPageChange(next);
    // A tall page leaves the reader at its foot: bring the new one into view.
    const list = event.currentTarget.closest("nav")?.previousElementSibling;
    if (list && list.getBoundingClientRect().top < 0) {
      list.scrollIntoView({ block: "start" });
    }
  };

  return (
    <nav className="pagination" aria-label={label}>
      <span className="text-small text-soft">
        {page * pageSize + 1}–{Math.min(total, (page + 1) * pageSize)} trong{" "}
        {total}
      </span>
      {problemPages.length ? (
        <span className="pagination-problems">
          Cần sửa ở trang
          {problemPages.map((problemPage) => (
            <Button
              key={problemPage}
              size="sm"
              aria-label={`Đến trang ${problemPage + 1} để sửa`}
              onClick={(event) => turnTo(problemPage, event)}
            >
              {problemPage + 1}
            </Button>
          ))}
        </span>
      ) : null}
      <div className="pagination-controls">
        <Button
          size="sm"
          aria-label="Trang trước"
          disabled={page === 0}
          onClick={(event) => turnTo(page - 1, event)}
        >
          Trước
        </Button>
        <span className="text-small" aria-live="polite">
          Trang {page + 1} / {pageCount}
        </span>
        <Button
          size="sm"
          aria-label="Trang sau"
          disabled={page === pageCount - 1}
          onClick={(event) => turnTo(page + 1, event)}
        >
          Sau
        </Button>
      </div>
    </nav>
  );
}
