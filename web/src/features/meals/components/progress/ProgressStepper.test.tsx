import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it } from "vitest";

import { ROLE } from "@/constants/roles";
import {
  CONTRACT_STATUS,
  EQUIPMENT_ISSUE_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import type { Contract, EquipmentIssue, Meal } from "@/lib/backend/types";
import { updateDemoState } from "@/lib/demoStore";

import { ProgressStepper } from "./ProgressStepper";

const meal: Meal = {
  id: "meal-1",
  orderId: "order-1",
  name: "Bữa tiệc",
  eventType: "Sinh nhật",
  address: "",
  startsAt: "2026-12-28T10:00:00+07:00",
  endsAt: "2026-12-28T14:00:00+07:00",
  equipmentStartsAt: null,
  equipmentEndsAt: null,
  originalServingTables: 10,
  servingTables: 10,
  setupTables: 10,
  plannedStaffByPosition: {},
  menuSetName: null,
  dishes: [],
  services: [],
  surcharge: 0,
  surchargeReason: "",
  survey: null,
  compensationPrices: {},
  price: {
    dishAmount: 0,
    serviceAmount: 0,
    deliveryFee: 0,
    surcharge: 0,
    taxRate: 0,
    taxAmount: 0,
    roundingDifference: 0,
    total: 0,
  },
  status: MEAL_STATUS.Serving,
  statusUpdatedBy: null,
  statusUpdatedAt: null,
};

const contract: Contract = {
  id: "contract-1",
  orderId: meal.orderId,
  number: "HD-0001",
  version: "1",
  issuedAt: "2026-12-20T10:00:00+07:00",
  depositDeadline: "2026-12-22T10:00:00+07:00",
  issuedTotal: 0,
  status: CONTRACT_STATUS.Active,
};

describe("ProgressStepper", () => {
  beforeEach(() => {
    updateDemoState({
      meals: [meal],
      contracts: [contract],
      issues: [],
      staffAssignments: [],
    });
  });

  it("shows both possible steps for a consultant without equipment issue data", () => {
    render(<ProgressStepper id={meal.id} roles={[ROLE.Consultant]} />);

    expect(
      screen.getByText(/nếu đã xuất dụng cụ.*chờ kiểm đếm.*chờ quyết toán/i)
    ).toBeInTheDocument();
    expect(screen.queryByText("Phiếu xuất dụng cụ")).not.toBeInTheDocument();
    expect(screen.queryByText(/^Thiếu \d/)).not.toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Kết thúc phục vụ" })
    ).toBeEnabled();
  });

  it.each([
    [EQUIPMENT_ISSUE_STATUS.Issued, "Đã xuất", /chuyển sang chờ kiểm đếm/i],
    [EQUIPMENT_ISSUE_STATUS.Draft, "Chưa xuất", /chuyển sang chờ quyết toán/i],
  ] as const)(
    "shows the storekeeper's next step for a %s issue",
    (status, label, hint) => {
      const issue: EquipmentIssue = {
        mealId: meal.id,
        status,
        lines: [{ equipmentName: "Bàn", quantity: 10 }],
        issuedAt:
          status === EQUIPMENT_ISSUE_STATUS.Issued ? meal.startsAt : null,
        issuedBy:
          status === EQUIPMENT_ISSUE_STATUS.Issued ? "storekeeper" : null,
      };
      updateDemoState({ issues: [issue] });

      render(<ProgressStepper id={meal.id} roles={[ROLE.Storekeeper]} />);

      expect(screen.getByText(label)).toBeInTheDocument();
      expect(screen.getByText(hint)).toBeInTheDocument();
      expect(screen.queryByText(/^Thiếu \d/)).not.toBeInTheDocument();
    }
  );
});
