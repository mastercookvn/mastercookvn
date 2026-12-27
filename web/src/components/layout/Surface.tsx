"use client";

import {
  createContext,
  use,
  useState,
  type ComponentProps,
  type ReactNode,
} from "react";

const SurfaceContext = createContext<HTMLElement | null | undefined>(undefined);

/**
 * Where a popup portals to. Looking the surface up in the document would find
 * the one of a previous page, which Next keeps mounted but hidden.
 * `null` makes Base UI wait for the element.
 */
export const useSurface = () => use(SurfaceContext);

export function Surface({
  surface,
  className,
  children,
}: {
  surface: "site" | "workspace";
  className?: ComponentProps<"div">["className"];
  children: ReactNode;
}) {
  const [element, setElement] = useState<HTMLDivElement | null>(null);

  return (
    <div ref={setElement} data-surface={surface} className={className}>
      <SurfaceContext value={element}>{children}</SurfaceContext>
    </div>
  );
}
