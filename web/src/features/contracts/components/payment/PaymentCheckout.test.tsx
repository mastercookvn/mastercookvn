import {
  act,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Contract } from "@/lib/backend/types";

const mocks = vi.hoisted(() => ({
  create: vi.fn(),
  status: vi.fn(),
  toast: vi.fn(),
  refresh: vi.fn(),
}));
vi.mock("@/lib/remote/contracts", () => ({
  createPaymentCheckout: mocks.create,
}));
vi.mock("@/lib/api/payments", () => ({
  getOnlinePaymentRequest: mocks.status,
}));
vi.mock("@/lib/remote/sync", () => ({
  refreshRemote: mocks.refresh,
}));
vi.mock("@/components/ui/Toast", () => ({ useToast: () => mocks.toast }));
vi.mock("@/hooks/useNow", () => ({
  useNow: () => Date.parse("2026-12-24T10:00:00Z"),
}));
vi.mock("@/hooks/useBusinessSettings", () => ({
  useBusinessSettings: () => ({ qrValidityMinutes: 15 }),
}));
const { PaymentCheckout } = await import("./PaymentCheckout");

const payment = {
  requestId: "request-1",
  contractId: "contract-1",
  status: "PENDING",
  amount: 100000,
  expiresAt: "2026-12-24T10:15:00Z",
  checkout: {
    action: "https://pay-sandbox.sepay.vn/v1/checkout/init",
    fields: [
      { name: "order_amount", value: "100000" },
      { name: "signature", value: "signed" },
    ],
  },
};

function renderCheckout() {
  return render(
    <PaymentCheckout
      contract={{ id: "contract-1" } as Contract}
      purpose="DEPOSIT"
      options={[{ value: "minimum", label: "Cọc tối thiểu", amount: 100000 }]}
    />
  );
}

describe("PaymentCheckout", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    sessionStorage.clear();
    mocks.create.mockResolvedValue({ ok: true, value: payment });
    mocks.refresh.mockResolvedValue(undefined);
  });
  afterEach(() => vi.restoreAllMocks());

  it("keeps Thanh toán wording and opens the signed sandbox form on one click", async () => {
    const forms: FormData[] = [];
    vi.spyOn(HTMLFormElement.prototype, "requestSubmit").mockImplementation(
      function (this: HTMLFormElement) {
        forms.push(new FormData(this));
      }
    );
    renderCheckout();
    await waitFor(() =>
      expect(screen.getByRole("button", { name: "Thanh toán" })).toBeEnabled()
    );
    fireEvent.click(screen.getByRole("button", { name: "Thanh toán" }));
    await waitFor(() => expect(forms).toHaveLength(1));
    expect(forms[0].get("order_amount")).toBe("100000");
    expect(forms[0].get("signature")).toBe("signed");
    expect(screen.queryByText("Thanh toán thử")).not.toBeInTheDocument();
    expect(screen.queryByText("Đã nhận thanh toán")).not.toBeInTheDocument();
  });

  it("prevents double creation while awaiting the backend", async () => {
    mocks.create.mockReturnValue(new Promise(() => {}));
    renderCheckout();
    const button = screen.getByRole("button", { name: "Thanh toán" });
    await waitFor(() => expect(button).toBeEnabled());
    fireEvent.click(button);
    fireEvent.click(button);
    expect(mocks.create).toHaveBeenCalledOnce();
    expect(
      screen.getByRole("button", { name: "Đang mở thanh toán…" })
    ).toBeDisabled();
  });

  it("does not resume another contract's cached checkout", async () => {
    sessionStorage.setItem(
      "payment-request:contract-1:DEPOSIT::",
      "foreign-request"
    );
    mocks.status.mockResolvedValue({
      ...payment,
      contractId: "foreign-contract",
    });
    await act(async () => {
      renderCheckout();
    });
    expect(screen.getByText("Số tiền cần trả")).toBeInTheDocument();
    expect(screen.queryByText("Mã thanh toán")).not.toBeInTheDocument();
  });

  it("refreshes contract data when a restored request has already succeeded", async () => {
    sessionStorage.setItem("payment-request:contract-1:DEPOSIT::", "request-1");
    mocks.status.mockResolvedValue({ ...payment, status: "SUCCEEDED" });
    renderCheckout();
    await waitFor(() => expect(mocks.refresh).toHaveBeenCalledOnce());
  });

  it("does not create another request while recovering a saved request", async () => {
    sessionStorage.setItem("payment-request:contract-1:DEPOSIT::", "request-1");
    mocks.status.mockReturnValue(new Promise(() => {}));
    renderCheckout();
    expect(screen.getByRole("button", { name: "Thanh toán" })).toBeDisabled();
    expect(mocks.create).not.toHaveBeenCalled();
  });
});
