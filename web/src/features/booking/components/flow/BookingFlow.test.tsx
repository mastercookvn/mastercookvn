import { act, render, screen, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { MENU_MODE } from "@/constants/booking";
import { OrderSummary } from "@/features/orders/components/on-behalf/OrderSummary";
import { estimatePrice } from "@/lib/api/booking";
import type { ResultOf } from "@/lib/api/operations";
import { NEW_BOOKING_MEAL, updateDemoState } from "@/lib/demoStore";
import { formatMoney } from "@/lib/format";

import { BookingFlow } from "./BookingFlow";

vi.mock("next/navigation", () => ({
  usePathname: () => "/booking",
  useRouter: () => ({}),
  useSearchParams: () => new URLSearchParams("step=review"),
}));
vi.mock("@/hooks/useToday", () => {
  const today = new Date(2027, 0, 10);
  return { useToday: () => today };
});
vi.mock("@/lib/api/booking", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/lib/api/booking")>()),
  estimatePrice: vi.fn(),
}));

const request = vi.mocked(estimatePrice);
const tetMeal = {
  ...NEW_BOOKING_MEAL,
  name: "Bữa Tết",
  eventType: "Họp mặt",
  date: "06/02/2027",
  address: "12 Lê Lợi, Quận 1",
  mode: MENU_MODE.Custom,
  dishIds: ["dish"],
};
const response = (
  dishAmount: number,
  surcharge: number
): ResultOf<"estimate"> => ({
  binding: false,
  meals: [
    {
      mealIndex: 0,
      deliveryFeePending: true,
      price: {
        dishAmount,
        surcharge,
        serviceAmount: 0,
        deliveryFee: 0,
        roundingDifference: 0,
        taxRate: 0,
        taxAmount: 0,
        total: dishAmount + surcharge,
      },
    },
  ],
  warnings: [],
  total: dishAmount + surcharge,
});
const summary = () => within(screen.getByRole("complementary"));

beforeEach(() => {
  request.mockReset();
  updateDemoState({
    synced: true,
    estimate: [tetMeal],
    bookingContact: { name: "Mai Anh", phone: "0903123456", note: "" },
    dishes: [
      {
        id: "dish",
        name: "Gỏi",
        price: 100000,
        category: "main",
        description: "",
        active: true,
      },
    ],
    services: [],
    menuSets: [],
  });
});

describe("booking quotes", () => {
  it("shows Spring's Tết surcharge on the public review", async () => {
    request.mockResolvedValue(response(1000000, 200000));
    render(<BookingFlow customer={null} />);

    expect(await screen.findByText(formatMoney(200000))).toBeVisible();
    expect(summary().getAllByText(formatMoney(1200000)).length).toBeGreaterThan(
      0
    );
    expect(request.mock.calls[0][0].meals[0]).not.toHaveProperty(
      "contactPhone"
    );
  });

  it("quotes complete meals on behalf of a customer without showing a partial order total", async () => {
    request.mockResolvedValue(response(1000000, 200000));
    render(<OrderSummary meals={[NEW_BOOKING_MEAL, tetMeal]} />);

    expect(await summary().findByText(formatMoney(1200000))).toBeVisible();
    expect(summary().getByText("Chưa đủ thông tin")).toBeVisible();
    expect(summary().getAllByText(formatMoney(1200000))).toHaveLength(1);
    expect(request.mock.calls[0][0].meals).toHaveLength(1);
  });

  it("ignores a superseded result when the draft changes", async () => {
    let completeOldRequest: (result: ResultOf<"estimate">) => void = () => {};
    request.mockReturnValueOnce(
      new Promise((resolve) => {
        completeOldRequest = resolve;
      })
    );
    request.mockResolvedValueOnce(response(2000000, 400000));
    const { rerender } = render(<OrderSummary meals={[tetMeal]} />);
    expect(await summary().findByText("Đang tạm tính…")).toBeVisible();
    await vi.waitFor(() => expect(request).toHaveBeenCalledTimes(1));

    rerender(<OrderSummary meals={[{ ...tetMeal, servingTables: 20 }]} />);
    expect((await summary().findAllByText(formatMoney(2400000))).length).toBe(
      2
    );
    await act(async () => completeOldRequest(response(1000000, 200000)));
    expect(summary().queryByText(formatMoney(1200000))).not.toBeInTheDocument();
    expect(summary().getAllByText(formatMoney(2400000))).toHaveLength(2);
  });

  it("reports a failed quote inline without displaying a guessed price", async () => {
    request.mockRejectedValue(new Error("offline"));
    render(<OrderSummary meals={[tetMeal]} />);

    expect(await summary().findByText(/Không tạm tính được/)).toBeVisible();
    expect(summary().queryByText(formatMoney(1134000))).not.toBeInTheDocument();
  });
});
