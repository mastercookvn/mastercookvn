import { useCallback, useEffect, useState } from "react";

export const RESOURCE_STATUS = {
  Loading: "loading",
  Ready: "ready",
  Failed: "failed",
} as const;

export type ResourceState<Data> =
  | { status: typeof RESOURCE_STATUS.Loading }
  | { status: typeof RESOURCE_STATUS.Ready; data: Data }
  | { status: typeof RESOURCE_STATUS.Failed; error: unknown };

/**
 * Loads backend data in the browser (the API base URL is served at request time);
 * `reload` refetches after a change. Pass a module-level `load`, not an inline closure.
 */
export function useApiResource<Data>(load: () => Promise<Data>) {
  const [state, setState] = useState<ResourceState<Data>>({
    status: RESOURCE_STATUS.Loading,
  });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let cancelled = false;
    load().then(
      (data) => {
        if (!cancelled) setState({ status: RESOURCE_STATUS.Ready, data });
      },
      (error: unknown) => {
        if (!cancelled) setState({ status: RESOURCE_STATUS.Failed, error });
      }
    );
    return () => {
      cancelled = true;
    };
  }, [load, version]);

  const reload = useCallback(() => setVersion((current) => current + 1), []);

  return { state, reload };
}
