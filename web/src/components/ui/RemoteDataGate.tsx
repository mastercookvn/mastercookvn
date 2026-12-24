"use client";

import type { ReactNode } from "react";

import { useDemoLoaded } from "@/lib/demoStore";

import { Skeleton } from "./Skeleton";

/** Skeleton until the shared records first load, so a panel never reports "no data" too early. */
export function RemoteDataGate({ children }: { children: ReactNode }) {
  const loaded = useDemoLoaded();
  if (loaded) return children;
  return (
    <div className="l-stack" role="status" aria-label="Đang tải dữ liệu">
      <Skeleton className="h-10" />
      <Skeleton className="h-96" />
    </div>
  );
}
