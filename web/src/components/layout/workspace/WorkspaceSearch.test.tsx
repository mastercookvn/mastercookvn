import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ORDER_CHANNEL } from "@/constants/orders";
import { CONTRACT_STATUS, ORDER_STATUS } from "@/constants/statuses";
import type { Contract, Order } from "@/lib/backend/types";
import { updateDemoState } from "@/lib/demoStore";

import { WorkspaceSearch } from "./WorkspaceSearch";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

const order: Order = {
  id: "order-1",
  code: "DH-0007",
  customerName: "Nguyễn Văn Đạt",
  customerPhone: "0900000007",
  channel: ORDER_CHANNEL.Online,
  status: ORDER_STATUS.Accepted,
  note: "",
  createdAt: "2026-12-01T08:00:00+07:00",
  createdBy: "customer",
  submissionKey: null,
  rejectionReason: null,
};

const contract: Contract = {
  id: "contract-1",
  number: "HD-0003",
  orderId: order.id,
  version: "1",
  issuedAt: "2026-12-02T08:00:00+07:00",
  depositDeadline: "2026-12-04T08:00:00+07:00",
  issuedTotal: 0,
  status: CONTRACT_STATUS.Active,
};

describe("WorkspaceSearch", () => {
  beforeEach(() => {
    push.mockClear();
    updateDemoState({ orders: [order], contracts: [contract] });
  });

  it("finds the order and its contract by customer name without tone marks", async () => {
    render(<WorkspaceSearch />);
    await userEvent.type(screen.getByRole("combobox"), "dat");

    expect(
      screen.getAllByRole("option").map((option) => option.textContent)
    ).toEqual([
      expect.stringContaining("Đơn DH-0007"),
      expect.stringContaining("Hợp đồng HD-0003"),
    ]);
  });

  it("lists the record holding the whole phrase before scattered matches", async () => {
    const named = (id: string, code: string, customerName: string): Order => ({
      ...order,
      id,
      code,
      customerName,
    });
    updateDemoState({
      orders: [
        named("a", "DH-0002", "Khách mẫu 1"),
        named("b", "DH-0013", "Khách mẫu 5"),
      ],
      contracts: [],
    });
    render(<WorkspaceSearch />);
    await userEvent.type(screen.getByRole("combobox"), "khach mau 1");

    expect(
      screen.getAllByRole("option").map((option) => option.textContent)
    ).toEqual([
      expect.stringContaining("Đơn DH-0002"),
      expect.stringContaining("Đơn DH-0013"),
    ]);
  });

  it("opens the highlighted record with the keyboard", async () => {
    render(<WorkspaceSearch />);
    await userEvent.type(
      screen.getByRole("combobox"),
      "0900000007{ArrowDown}{Enter}"
    );

    expect(push).toHaveBeenCalledWith("/admin/contracts/HD-0003");
  });

  it("says so when nothing matches", async () => {
    render(<WorkspaceSearch />);
    await userEvent.type(screen.getByRole("combobox"), "zzz");

    expect(screen.getByRole("status")).toHaveTextContent("zzz");
  });
});
