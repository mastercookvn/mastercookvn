import type { ReactNode } from "react";

import { cn } from "@/lib/utils";

export function Alert({
  id,
  tone,
  className,
  children,
}: {
  id?: string;
  tone: "wait" | "error" | "good" | "info";
  className?: string;
  children: ReactNode;
}) {
  return (
    <div id={id} className={cn("alert", `alert-${tone}`, className)}>
      {children}
    </div>
  );
}
