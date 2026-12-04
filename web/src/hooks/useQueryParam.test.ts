import { act, renderHook } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { useQueryParam } from "./useQueryParam";

vi.mock("next/navigation", () => ({
  usePathname: () => "/menu",
  useSearchParams: () => new URLSearchParams(window.location.search),
}));

describe("useQueryParam", () => {
  it.each([false, true])(
    "preserves anchors and other filters (replace=%s)",
    (replace) => {
      window.history.replaceState(null, "", "/menu?tab=dishes#dish-1");
      const { result } = renderHook(() => useQueryParam("q", { replace }));
      act(() => result.current[1]("gà"));
      expect(window.location.hash).toBe("#dish-1");
      expect(new URLSearchParams(window.location.search).get("tab")).toBe(
        "dishes"
      );
      expect(new URLSearchParams(window.location.search).get("q")).toBe("gà");
      act(() => result.current[1](null));
      expect(window.location.href).toContain("/menu?tab=dishes#dish-1");
    }
  );
});
