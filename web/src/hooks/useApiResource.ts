import { useCallback, useEffect, useState } from "react";

import { notifyApiError } from "@/lib/errorNotices";

export const RESOURCE_STATUS = {
  Loading: "loading",
  Ready: "ready",
  Failed: "failed",
} as const;

export type ResourceState<Data> =
  | { status: typeof RESOURCE_STATUS.Loading }
  | { status: typeof RESOURCE_STATUS.Ready; data: Data }
  | { status: typeof RESOURCE_STATUS.Failed; error: unknown };

type Settled<Data> = {
  load: () => Promise<Data>;
  state: ResourceState<Data>;
};

/**
 * Loads backend data in the browser (the API base URL is served at request time);
 * `reload` refetches after a change. Pass a module-level `load`, or one memoized on its
 * inputs (such as a month): a new `load` shows Loading instead of the previous input's data.
 */
export function useApiResource<Data>(load: () => Promise<Data>) {
  const [settled, setSettled] = useState<Settled<Data> | null>(null);
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let cancelled = false;
    load().then(
      (data) => {
        if (cancelled) return;
        setSettled({
          load,
          state: { status: RESOURCE_STATUS.Ready, data },
        });
      },
      (error: unknown) => {
        if (cancelled) return;
        notifyApiError(error);
        setSettled({
          load,
          state: { status: RESOURCE_STATUS.Failed, error },
        });
      }
    );
    return () => {
      cancelled = true;
    };
  }, [load, version]);

  const reload = useCallback(() => setVersion((current) => current + 1), []);

  // A reload keeps showing the current data; only a different input starts from Loading.
  const state: ResourceState<Data> =
    settled && settled.load === load
      ? settled.state
      : { status: RESOURCE_STATUS.Loading };

  return { state, reload };
}
