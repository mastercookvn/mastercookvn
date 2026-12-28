import { render, screen, within } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";

import { EQUIPMENT_BASIS } from "@/constants/equipment";
import { STAFF_POSITION, STAFF_TYPE } from "@/constants/staffing";
import {
  CONTRACT_STATUS,
  EQUIPMENT_ISSUE_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { apiRequest } from "@/lib/api/client";
import { assignmentErrors } from "@/lib/backend/assignments";
import type { Contract, Meal } from "@/lib/backend/types";
import { readDemoState, updateDemoState } from "@/lib/demoStore";
import { formatMoney } from "@/lib/format";
import type { EquipmentType } from "@/models/equipment";
import type { Staff } from "@/models/people";

import { CountPanel } from "./count/CountPanel";
import { EquipmentIssueTable } from "./issue/EquipmentIssueTable";
import { StaffingPanel } from "./staffing/StaffingPanel";

vi.mock("next/navigation", () => ({ useRouter: () => ({}) }));

vi.mock("@/lib/api/client", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/lib/api/client")>()),
  apiRequest: vi.fn(),
}));

const equipment: EquipmentType = {
  id: "tent",
  name: "Rạp",
  unit: "cái",
  basis: EQUIPMENT_BASIS.Manual,
  rate: null,
  reserve: null,
  minimum: 0,
  compensation: 500000,
  purchasePrice: 0,
  owned: 10,
  ready: 10,
  inUse: 0,
  damaged: 0,
};
const meal: Meal = {
  id: "meal",
  orderId: "order",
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
  status: MEAL_STATUS.Confirmed,
  statusUpdatedBy: null,
  statusUpdatedAt: null,
};
const contract: Contract = {
  id: "contract",
  orderId: meal.orderId,
  number: "HD-0001",
  version: "1",
  issuedAt: "2026-12-20T10:00:00+07:00",
  depositDeadline: "2026-12-22T10:00:00+07:00",
  issuedTotal: 0,
  status: CONTRACT_STATUS.Active,
};

beforeEach(() => {
  updateDemoState({
    contracts: [contract],
    equipment: [equipment],
    issues: [],
    countReports: [],
    staff: [],
    staffAssignments: [],
  });
});

it("does not open the assignment editor once preparation starts", () => {
  updateDemoState({ meals: [{ ...meal, status: MEAL_STATUS.Preparing }] });
  render(<StaffingPanel id={meal.id} />);

  expect(
    screen.queryByRole("button", { name: "Lưu phân công" })
  ).not.toBeInTheDocument();
});

it("rejects a person whose position differs from the assignment before saving", () => {
  const cook: Staff = {
    id: "cook",
    phone: "0900000000",
    name: "An",
    position: STAFF_POSITION.Cook,
    active: true,
    type: STAFF_TYPE.Permanent,
    hasAccount: false,
  };
  updateDemoState({ meals: [meal], staff: [cook] });

  expect(
    assignmentErrors(readDemoState(), meal.id, [
      {
        staffPhone: cook.phone,
        position: STAFF_POSITION.Server,
        task: "",
        startsAt: "2026-12-28T07:00:00+07:00",
        endsAt: meal.endsAt,
      },
    ])
  ).toEqual([expect.stringMatching(/không đúng vị trí/i)]);
});

it("uses reserved manual equipment quantities before a draft exists", async () => {
  vi.mocked(apiRequest).mockResolvedValue({ [equipment.id]: 4 });
  updateDemoState({ meals: [{ ...meal, status: MEAL_STATUS.Preparing }] });
  render(<EquipmentIssueTable id={meal.id} />);

  const row = await screen.findByRole("row", { name: /Rạp/ });
  expect(within(row).getAllByRole("cell")[1]).toHaveTextContent(/^4$/);
  expect(screen.getByLabelText("Thực xuất Rạp")).toHaveValue("4");
});

it("shows the issue line's contract price rather than the current catalog price", () => {
  const compensationUnitPriceSnapshot = 170000;
  const line = {
    equipmentName: equipment.name,
    quantity: 1,
    compensationUnitPriceSnapshot,
  };
  updateDemoState({
    meals: [{ ...meal, status: MEAL_STATUS.AwaitingCount }],
    issues: [
      {
        mealId: meal.id,
        status: EQUIPMENT_ISSUE_STATUS.Issued,
        lines: [line],
        issuedAt: meal.startsAt,
        issuedBy: null,
      },
    ],
  });
  render(<CountPanel id={meal.id} />);

  expect(
    screen.getByText(formatMoney(compensationUnitPriceSnapshot))
  ).toBeInTheDocument();
  expect(
    screen.queryByText(formatMoney(equipment.compensation))
  ).not.toBeInTheDocument();
});
