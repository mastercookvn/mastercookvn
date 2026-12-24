import { afterEach, expect, it, vi } from "vitest";

vi.mock("./load", () => ({
  forgetRecipes: vi.fn(),
  loadRemoteState: vi.fn(),
}));

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

it("clears the previous customer's records when a namesake signs in and loading fails", async () => {
  const { readDemoState, updateDemoState } = await import("@/lib/demoStore");
  const { forgetRecipes, loadRemoteState } = await import("./load");
  const { refreshRemote } = await import("./sync");
  const session = { kind: "customer", name: "Nguyễn An", phone: "0901234567" };
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValueOnce({ ok: true, json: async () => session })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ ...session, phone: "0907654321" }),
      })
  );
  vi.mocked(loadRemoteState).mockResolvedValueOnce({});
  await refreshRemote();
  updateDemoState({
    settlementViews: {
      "previous-customer-meal": {
        payable: 1000000,
        compensation: 0,
        paid: 500000,
        refunded: 0,
        balance: 500000,
      },
    },
  });
  vi.mocked(loadRemoteState).mockRejectedValueOnce(new Error("Network failed"));
  const log = vi.spyOn(console, "error").mockImplementation(() => {});

  await refreshRemote();

  expect(readDemoState().settlementViews).toEqual({});
  expect(forgetRecipes).toHaveBeenCalledOnce();
  expect(readDemoState().syncError).toBeTruthy();
  expect(log).toHaveBeenCalled();
});
