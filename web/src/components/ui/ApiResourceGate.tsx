import type { ReactNode } from "react";

import { RESOURCE_STATUS, type ResourceState } from "@/hooks/useApiResource";

import { ApiErrorState } from "./ApiErrorState";
import { Skeleton } from "./Skeleton";

/** Skeleton while loading, the shared error state on failure, then the loaded panel. */
export function ApiResourceGate<Data>({
  title,
  state,
  onRetry,
  children,
}: {
  /** What is loading, for screen readers. */
  title: string;
  state: ResourceState<Data>;
  onRetry: () => void;
  children: (data: Data) => ReactNode;
}) {
  if (state.status === RESOURCE_STATUS.Ready) return children(state.data);
  if (state.status === RESOURCE_STATUS.Failed) {
    return <ApiErrorState error={state.error} onRetry={onRetry} />;
  }
  return (
    <div className="l-stack" role="status" aria-label={`Đang tải ${title}`}>
      <Skeleton className="h-10" />
      <Skeleton className="h-96" />
    </div>
  );
}
