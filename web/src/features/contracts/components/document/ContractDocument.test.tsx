import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import {
  ADDENDUM_STATUS,
  CONFIRMATION_METHOD,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import type { IssuedMeal } from "@/lib/backend/types";

import type { ContractView } from "../../lib/contractView";

import { ContractDocument } from "./ContractDocument";

const issuedMeal: IssuedMeal = {
  id: "meal-1",
  eventType: "Tiệc cưới",
  address: "12 Nguyễn Trãi",
  startsAt: "2027-02-10T17:30:00+07:00",
  endsAt: "2027-02-10T20:30:00+07:00",
  servingTables: 10,
  setupTables: 10,
  dishes: [{ dishId: "d1", name: "Gà hấp", unitPrice: 320000 }],
  services: [],
  price: {
    dishAmount: 3200000,
    serviceAmount: 0,
    deliveryFee: 60000,
    surcharge: 200000,
    taxRate: 0.08,
    taxAmount: 276800,
    roundingDifference: 200,
    total: 3737000,
  },
  surchargeReason: "Khuân vác hẻm nhỏ",
  compensations: [{ equipmentName: "Chén sứ", unitPrice: 25000 }],
};

function contractViewOf(overrides: Partial<ContractView> = {}): ContractView {
  return {
    contract: {
      id: "contract-1",
      number: "HD-1",
      orderId: "order-1",
      version: "v1",
      issuedAt: "2026-03-05T09:00:00+07:00",
      depositDeadline: "2026-03-06T09:00:00+07:00",
      issuedTotal: 3737000,
      status: CONTRACT_STATUS.Active,
      termsText: "Chuẩn bị mặt bằng trước 14:00.\nMột bàn chay.",
      customerAddress: "45 Lê Lợi",
      issuedMeals: [issuedMeal],
    },
    order: {
      customerName: "Nguyễn Thị Lan",
      customerPhone: "0911222333",
    },
    meals: [],
    addenda: [],
    cancellations: [],
    confirmation: null,
    terms: DEFAULT_BUSINESS_SETTINGS,
    ...overrides,
  } as unknown as ContractView;
}

const text = () => document.body.textContent ?? "";

describe("ContractDocument", () => {
  it("prints what was recorded at issuance", () => {
    render(<ContractDocument view={contractViewOf()} />);
    expect(text()).toContain("Hôm nay, ngày 05 tháng 03 năm 2026");
    expect(text()).toContain("45 Lê Lợi");
    expect(text()).toContain("Gà hấp");
    expect(text()).toContain("Khuân vác hẻm nhỏ");
    expect(screen.getByText("Một bàn chay.")).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Chén sứ" })).toBeInTheDocument();
  });

  it("appends later changes without rewriting the signed meals", () => {
    render(
      <ContractDocument
        view={contractViewOf({
          meals: [
            {
              id: "meal-1",
              name: "Lễ vu quy",
              startsAt: issuedMeal.startsAt,
              servingTables: 12,
              status: MEAL_STATUS.Cancelled,
              survey: null,
            },
          ] as unknown as ContractView["meals"],
          addenda: [
            {
              id: "a1",
              number: "PL-1",
              mealId: "meal-1",
              status: ADDENDUM_STATUS.Applied,
              before: { servingTables: 10, dishes: [], total: 3737000 },
              after: { servingTables: 12, dishes: [], total: 4429000 },
              difference: 692000,
              extraDeposit: 0,
              createdAt: "2026-03-07T09:00:00+07:00",
            },
          ] as unknown as ContractView["addenda"],
        })}
      />
    );
    expect(text()).toContain("10 bàn ăn");
    expect(text()).toContain("PL-1");
    expect(text()).toContain("10 → 12");
    expect(text()).toContain("Bữa đã hủy");
  });

  it("tells a paper signature apart from an online one", () => {
    render(
      <ContractDocument
        view={contractViewOf({
          confirmation: {
            method: CONFIRMATION_METHOD.Paper,
            signerName: "Lan",
            signedAt: "2026-03-05T10:00:00+07:00",
            version: "v1",
            accountPhone: null,
          } as unknown as ContractView["confirmation"],
        })}
      />
    );
    expect(text()).toContain("Đã ký bản giấy");
    expect(text()).not.toContain("Đã xác nhận trực tuyến bằng tài khoản");
  });
});
