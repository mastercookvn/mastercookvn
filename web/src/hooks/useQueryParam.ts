"use client";

import { usePathname, useSearchParams } from "next/navigation";
import { useCallback } from "react";

/**
 * pushState syncs into useSearchParams, so no server round trip. `replace`
 * keeps typing out of the back button's history.
 */
export function useQueryParam(
  name: string,
  { replace = false }: { replace?: boolean } = {}
) {
  const searchParams = useSearchParams();
  const pathname = usePathname();
  const value = searchParams.get(name);

  const setValue = useCallback(
    (next: string | null) => {
      const params = new URLSearchParams(window.location.search);
      if (next === null) {
        params.delete(name);
      } else {
        params.set(name, next);
      }
      const query = params.toString();
      const url = `${pathname}${query ? `?${query}` : ""}${window.location.hash}`;
      if (replace) window.history.replaceState(null, "", url);
      else window.history.pushState(null, "", url);
    },
    [name, pathname, replace]
  );

  return [value, setValue] as const;
}
