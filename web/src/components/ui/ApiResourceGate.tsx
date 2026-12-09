import type { ReactNode } from "react";

import { RESOURCE_STATUS, type ResourceState } from "@/hooks/useApiResource";

import { ApiErrorState } from "./ApiErrorState";
import { PanelHeader } from "./PanelHeader";
import { Skeleton } from "./Skeleton";

/** Skeleton while loading, the shared error state on failure, then the loaded panel. */
export function ApiResourceGate<Data>({
  title,
  state,
  onRetry,
  children,
}: {
  title: string;
  state: ResourceState<Data>;
  onRetry: () => void;
  children: (data: Data) => ReactNode;
}) {
  if (state.status === RESOURCE_STATUS.Ready) return children(state.data);
  return (
    <>
      <PanelHeader title={title} />
      {state.status === RESOURCE_STATUS.Loading ? (
        <Skeleton className="h-96" />
      ) : (
        <ApiErrorState error={state.error} onRetry={onRetry} />
      )}
    </>
  );
}
