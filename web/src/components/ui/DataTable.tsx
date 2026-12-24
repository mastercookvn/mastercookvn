"use client";

import { isValidElement, useState, type ReactNode } from "react";

import { SearchIcon } from "@/components/icons";
import { PAGE_SIZE } from "@/constants/pagination";
import { usePagination } from "@/hooks/usePagination";

import { DataTableRow, type RowAction } from "./DataTableRow";
import { Pagination } from "./Pagination";
import { PanelToolbar } from "./PanelToolbar";
import type { Column } from "./tableColumns";
import { foldText } from "@/lib/search";

/** Below this many rows the whole table fits on screen, so no search box. */
const SEARCH_MIN_ROWS = 4;

type DataTableProps = {
  columns: (ReactNode | Column)[];
  rows: ReactNode[][];
  rowActions?: (RowAction | undefined)[];
  /** Marks rows whose input has to be corrected. */
  rowProblems?: boolean[];
  /** Complete <td> cells. */
  foot?: ReactNode;
  searchPlaceholder?: string;
  searchable?: boolean;
  alwaysShowSearch?: boolean;
  /** Controls beside the search box that narrow the list. */
  filters?: ReactNode;
  /** Buttons at the right end of the toolbar, the primary one last. */
  actions?: ReactNode;
  /** Goes back to the first page when it changes, such as the chosen filter. */
  resetKey?: string;
  /** One line under the toolbar. */
  hint?: string;
  /** Alerts about the whole list, between the toolbar and the table. */
  notice?: ReactNode;
  /** Shown when there is no record at all. */
  emptyText?: ReactNode;
  /** Names the scrollable region for screen readers. */
  label?: string;
};

function isColumn(value: ReactNode | Column): value is Column {
  return typeof value === "object" && value !== null && "label" in value;
}

/** Visible text of a cell, so search works on badges and links too. */
function nodeText(node: ReactNode): string {
  if (typeof node === "string" || typeof node === "number") return String(node);
  if (Array.isArray(node)) return node.map(nodeText).join(" ");
  if (isValidElement<{ children?: ReactNode }>(node)) {
    return nodeText(node.props.children);
  }
  return "";
}

export function DataTable({
  columns,
  rows,
  rowActions,
  rowProblems,
  foot,
  searchPlaceholder = "Tìm trong danh sách",
  searchable = true,
  alwaysShowSearch = false,
  filters,
  actions,
  hint,
  notice,
  resetKey,
  emptyText = "Chưa có dữ liệu.",
  label = "Bảng dữ liệu",
}: DataTableProps) {
  const [query, setQuery] = useState("");
  const normalized = columns.map((column) =>
    isColumn(column) ? column : { label: column }
  );
  const showSearch =
    searchable &&
    (alwaysShowSearch || rows.length >= SEARCH_MIN_ROWS || query !== "");
  const needle = foldText(query.trim());
  const visible = rows
    .map((cells, index) => ({ cells, index }))
    .filter(
      ({ cells }) => needle === "" || foldText(nodeText(cells)).includes(needle)
    );
  const { pageItems, pagination } = usePagination(
    visible,
    PAGE_SIZE.TableRows,
    {
      resetKey: `${resetKey ?? ""}|${needle}`,
    }
  );

  return (
    <div className="data-table">
      {showSearch || filters || actions ? (
        <PanelToolbar actions={actions} hint={hint}>
          {showSearch ? (
            <label className="table-search-box">
              <SearchIcon size={16} />
              <input
                type="search"
                className="input"
                placeholder={searchPlaceholder}
                aria-label={searchPlaceholder}
                value={query}
                onChange={(event) => setQuery(event.target.value)}
              />
            </label>
          ) : null}
          {filters}
          {needle || filters || actions ? (
            <span className="panel-toolbar-count">
              {needle ? `${visible.length} / ${rows.length}` : rows.length} dòng
            </span>
          ) : null}
        </PanelToolbar>
      ) : null}
      {notice}
      <div
        className="table-frame"
        role="region"
        aria-label={label}
        tabIndex={0}
      >
        <table className="is-stackable table">
          <thead>
            <tr>
              {normalized.map((column, index) => (
                <th
                  key={index}
                  className={column.numeric ? "is-num" : undefined}
                >
                  {column.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {pageItems.map(({ cells, index: rowIndex }) => (
              <DataTableRow key={rowIndex} action={rowActions?.[rowIndex]}>
                {cells.map((cell, cellIndex) => (
                  <td
                    key={cellIndex}
                    data-label={
                      typeof normalized[cellIndex]?.label === "string"
                        ? normalized[cellIndex].label
                        : undefined
                    }
                    className={
                      normalized[cellIndex]?.numeric ? "is-num" : undefined
                    }
                  >
                    {cell}
                  </td>
                ))}
              </DataTableRow>
            ))}
            {visible.length === 0 ? (
              <tr>
                <td colSpan={normalized.length} className="table-empty">
                  {needle
                    ? `Không có dòng nào khớp “${query.trim()}”.`
                    : emptyText}
                </td>
              </tr>
            ) : null}
          </tbody>
          {foot ? (
            <tfoot>
              <tr>{foot}</tr>
            </tfoot>
          ) : null}
        </table>
      </div>
      <Pagination
        {...pagination}
        label={`Phân trang: ${label}`}
        problems={visible.flatMap(({ index }, position) =>
          rowProblems?.[index] ? [position] : []
        )}
      />
    </div>
  );
}
