import { act, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const mocks = vi.hoisted(() => ({
  status: vi.fn(),
  refresh: vi.fn(),
}));
vi.mock("@/lib/api/payments", () => ({
  getOnlinePaymentRequest: mocks.status,
}));
vi.mock("@/lib/remote/sync", () => ({ refreshRemote: mocks.refresh }));

const { PaymentReturnPage } = await import("./PaymentReturnPage");
const requestId = "11111111-1111-4111-8111-111111111111";

describe("PaymentReturnPage", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    vi.clearAllMocks();
    window.history.replaceState(
      null,
      "",
      `/payment-return?requestId=${requestId}&outcome=success`
    );
    mocks.refresh.mockResolvedValue(undefined);
  });
  afterEach(() => vi.useRealTimers());

  it("does not trust success in the return URL and polls until verified", async () => {
    mocks.status
      .mockResolvedValueOnce({ requestId, status: "PENDING", amount: 100000 })
      .mockResolvedValueOnce({
        requestId,
        status: "SUCCEEDED",
        amount: 100000,
      });
    await act(async () => {
      render(<PaymentReturnPage />);
    });
    expect(screen.getByText(/Đang chờ xác nhận/)).toBeInTheDocument();
    expect(screen.queryByText("Đã nhận thanh toán")).not.toBeInTheDocument();
    await act(async () => {
      await vi.advanceTimersByTimeAsync(4000);
    });
    expect(screen.getByText("Đã nhận thanh toán")).toBeInTheDocument();
    expect(mocks.refresh).toHaveBeenCalledOnce();
  });

  it("shows lookup failure without claiming payment succeeded", async () => {
    mocks.status.mockRejectedValue(new Error("unavailable"));
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    await act(async () => {
      render(<PaymentReturnPage />);
    });
    expect(screen.getByRole("alert")).toHaveTextContent(/Không thể kiểm tra/);
    expect(screen.queryByText("Đã nhận thanh toán")).not.toBeInTheDocument();
    vi.restoreAllMocks();
  });

  it("rejects a missing request reference", async () => {
    window.history.replaceState(null, "", "/payment-return?outcome=success");
    await act(async () => {
      render(<PaymentReturnPage />);
    });
    expect(screen.getByRole("alert")).toHaveTextContent(/Thiếu mã/);
    expect(mocks.status).not.toHaveBeenCalled();
  });
});
