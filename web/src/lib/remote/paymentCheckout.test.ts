import { beforeEach, expect, it, vi } from "vitest";

const mocks = vi.hoisted(() => ({
  request: vi.fn(),
  key: vi.fn(),
}));

vi.mock("@/lib/api/payments", () => ({
  requestOnlinePayment: mocks.request,
}));
vi.mock("@/lib/api/client", () => ({
  newIdempotencyKey: mocks.key,
}));

beforeEach(() => {
  vi.resetModules();
  vi.clearAllMocks();
  sessionStorage.clear();
  mocks.key.mockReturnValueOnce("first-key").mockReturnValue("second-key");
});

it("reuses an uncertain creation key after a reload and saves the request before clearing it", async () => {
  mocks.request.mockRejectedValueOnce(new Error("connection lost"));
  let { createPaymentCheckout } = await import("./contracts");
  await createPaymentCheckout("contract-1", { amount: 100 }, "request-slot");
  vi.resetModules();
  ({ createPaymentCheckout } = await import("./contracts"));
  mocks.request.mockResolvedValueOnce({ requestId: "request-1" });
  await createPaymentCheckout("contract-1", { amount: 100 }, "request-slot");
  expect(mocks.request.mock.calls.map((call) => call[1])).toEqual([
    "first-key",
    "first-key",
  ]);
  expect(sessionStorage.getItem("request-slot")).toBe("request-1");
});
