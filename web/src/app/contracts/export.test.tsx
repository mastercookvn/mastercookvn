import { render, screen } from "@testing-library/react";
import { afterAll, describe, expect, it, vi } from "vitest";

import { ContractDocumentPage } from "@/features/contracts/pages/ContractDocumentPage";

import Layout from "./layout";

vi.mock("next/navigation", () => ({
  usePathname: () => "/contracts/HD-1/document",
}));

const meal = {
  mealId: "meal-1",
  eventType: "Tiệc cưới",
  address: "12 Nguyễn Trãi",
  startsAt: "2027-02-10T17:30:00+07:00",
  endsAt: "2027-02-10T20:30:00+07:00",
  servingTables: 10,
  setupTables: 10,
  dishes: [{ dishId: "d1", dishNameSnapshot: "Gà hấp" }],
  services: [],
  price: { total: 3737000 },
  compensationPrices: [],
};

const contract = {
  id: "contract-1",
  number: "HD-1",
  orderId: "order-1",
  status: "AWAITING_CONFIRMATION_AND_DEPOSIT",
  contentVersion: "v1",
  termsSnapshot: "Chuẩn bị mặt bằng trước 14:00.",
  customerAddress: "45 Lê Lợi",
  issuedMeals: [meal],
  originalTotalValue: 3737000,
  currentTotalValue: 3737000,
  issuedAt: "2026-03-05T09:00:00+07:00",
  depositDeadline: "2026-03-06T09:00:00+07:00",
};

const RESPONSES: Record<string, unknown> = {
  "/api/session": {
    kind: "staff",
    name: "Tư vấn",
    phone: "0900000001",
    roles: ["CONSULTANT"],
  },
  "/api/config": { apiBaseUrl: "http://api.test" },
  "/api/auth/token": { accessToken: "test-token", expiresIn: 900 },
  "/api/v1/contracts": { items: [{ id: "contract-1" }] },
  "/api/v1/contracts/contract-1": contract,
};

vi.stubGlobal(
  "fetch",
  vi.fn(async (input: string) => {
    const path = new URL(input, "http://web.test").pathname;
    return new Response(JSON.stringify(RESPONSES[path] ?? { items: [] }), {
      headers: { "Content-Type": "application/json" },
    });
  })
);

afterAll(() => vi.unstubAllGlobals());

describe("contract export", () => {
  // "Xuất hợp đồng" opens a new tab, which starts with no records at all.
  it("loads the contract and prints it in a fresh tab", async () => {
    render(
      <Layout params={Promise.resolve({})}>
        <ContractDocumentPage number="HD-1" />
      </Layout>
    );
    expect(screen.getByText("Đang tải hợp đồng…")).toBeInTheDocument();
    expect(await screen.findByText("45 Lê Lợi")).toBeInTheDocument();
    expect(document.body.textContent).toContain("Gà hấp");
  });
});
