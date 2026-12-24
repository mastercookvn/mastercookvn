"use client";

import { useState } from "react";

/**
 * One page of `items`. A new `resetKey` (search or filter) starts from the first
 * page; a new `focusIndex` turns to the page holding that item.
 */
export function usePagination<T>(
  items: readonly T[],
  pageSize: number,
  { resetKey = "", focusIndex = -1 } = {}
) {
  const [state, setState] = useState({ resetKey, focusIndex: -1, page: 0 });
  const pageCount = Math.max(1, Math.ceil(items.length / pageSize));

  if (state.resetKey !== resetKey || state.focusIndex !== focusIndex) {
    const kept = state.resetKey === resetKey ? state.page : 0;
    setState({
      resetKey,
      focusIndex,
      page: focusIndex >= 0 ? Math.floor(focusIndex / pageSize) : kept,
    });
  }

  const page = Math.min(state.page, pageCount - 1);
  const offset = page * pageSize;

  return {
    offset,
    pageItems: items.slice(offset, offset + pageSize),
    pagination: {
      page,
      pageSize,
      total: items.length,
      onPageChange: (next: number) =>
        setState({ resetKey, focusIndex, page: next }),
    },
  };
}
