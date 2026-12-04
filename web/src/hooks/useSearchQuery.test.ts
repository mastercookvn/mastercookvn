import { act, renderHook } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { useSearchQuery } from "./useSearchQuery";

const url = vi.hoisted(() => ({ query: "", set: vi.fn() }));
vi.mock("./useQueryParam", () => ({
  useQueryParam: () => [url.query, url.set],
}));

describe("useSearchQuery URL synchronization", () => {
  it("accepts navigation back to an acknowledged search without reverting newer typing", () => {
    url.query = "";
    const { result, rerender } = renderHook(() => useSearchQuery());
    act(() => result.current[1]("ga"));
    act(() => result.current[1]("ga nuong"));
    url.query = "ga";
    rerender();
    expect(result.current[0]).toBe("ga nuong");
    url.query = "ga nuong";
    rerender();
    url.query = "ga";
    rerender();
    expect(result.current[0]).toBe("ga");
  });
});
