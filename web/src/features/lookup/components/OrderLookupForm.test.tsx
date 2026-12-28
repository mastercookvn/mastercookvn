import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it } from "vitest";

import { updateDemoState } from "@/lib/demoStore";

import { OrderLookupForm } from "./OrderLookupForm";

const CODE = "DT-300baca6-884f-4974-99b0-2bdf6022a9ed";

const lookUp = (phone: string, code: string) => {
  fireEvent.change(screen.getByLabelText("Số điện thoại"), {
    target: { value: phone },
  });
  fireEvent.change(screen.getByLabelText("Mã đơn"), {
    target: { value: code },
  });
  fireEvent.click(screen.getByRole("button", { name: "Tra cứu" }));
};

beforeEach(() => {
  updateDemoState({
    synced: true,
    orders: [
      {
        id: "order",
        code: CODE,
        customerName: "Mai Anh",
        customerPhone: "0903123456",
        channel: "ONLINE",
        status: "PENDING",
        note: "",
        createdAt: "2027-01-10T09:00:00+07:00",
        createdBy: "",
        submissionKey: null,
        rejectionReason: null,
      },
    ],
    meals: [],
    contracts: [],
  });
});

describe("OrderLookupForm", () => {
  it.each([CODE, CODE.toUpperCase(), `  ${CODE} `])(
    "finds the order for the code %s",
    async (typed) => {
      render(<OrderLookupForm />);

      lookUp("0903 123 456", typed);

      expect(await screen.findByText(CODE)).toBeInTheDocument();
    }
  );

  it("does not show the order for another phone", async () => {
    render(<OrderLookupForm />);

    lookUp("0912345678", CODE);

    expect(await screen.findByText(/Không tìm thấy đơn/)).toBeInTheDocument();
    expect(screen.queryByText(CODE)).not.toBeInTheDocument();
  });
});
