import { act, renderHook, waitFor } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { RESOURCE_STATUS, useApiResource } from "./useApiResource";

const loaderOf = (value: string) => () => Promise.resolve(value);

describe("useApiResource", () => {
  it("starts from Loading when the input changes instead of showing the previous data", async () => {
    const november = loaderOf("2026-11");
    const december = loaderOf("2026-12");
    const { result, rerender } = renderHook(
      ({ load }) => useApiResource(load),
      { initialProps: { load: november } }
    );
    await waitFor(() =>
      expect(result.current.state).toEqual({
        status: RESOURCE_STATUS.Ready,
        data: "2026-11",
      })
    );

    rerender({ load: december });
    expect(result.current.state.status).toBe(RESOURCE_STATUS.Loading);
    await waitFor(() =>
      expect(result.current.state).toEqual({
        status: RESOURCE_STATUS.Ready,
        data: "2026-12",
      })
    );
  });

  it("keeps the current data while reloading", async () => {
    let calls = 0;
    const load = () => Promise.resolve(++calls);
    const { result } = renderHook(() => useApiResource(load));
    await waitFor(() =>
      expect(result.current.state).toEqual({
        status: RESOURCE_STATUS.Ready,
        data: 1,
      })
    );

    act(() => result.current.reload());
    expect(result.current.state).toEqual({
      status: RESOURCE_STATUS.Ready,
      data: 1,
    });
    await waitFor(() =>
      expect(result.current.state).toEqual({
        status: RESOURCE_STATUS.Ready,
        data: 2,
      })
    );
  });

  it("reports a failed load", async () => {
    const failure = new Error("offline");
    const load = () => Promise.reject(failure);
    const { result } = renderHook(() => useApiResource(load));
    await waitFor(() =>
      expect(result.current.state).toEqual({
        status: RESOURCE_STATUS.Failed,
        error: failure,
      })
    );
  });
});
