import { beforeEach, describe, expect, it, vi } from "vitest";

import { ROLE, type Role } from "@/constants/roles";
import { apiRequest } from "@/lib/api/client";

import { forgetRecipes, loadRemoteState } from "./load";

vi.mock("@/lib/api/client", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/lib/api/client")>()),
  apiRequest: vi.fn(),
}));

const request = vi.mocked(apiRequest);
const loadFor = (...roles: Role[]) =>
  loadRemoteState({ kind: "staff", name: "Nhân viên", phone: "", roles });

beforeEach(() => {
  forgetRecipes();
  request.mockReset();
  request.mockImplementation(async ({ path }) => {
    switch (path) {
      case "/dishes":
        return { items: [{ id: "dish" }] };
      case "/dishes/dish/recipe":
        return { dishId: "dish", lines: [] };
      case "/booking-policy":
        return {};
      case "/operational-policy":
        return {
          staffArrivalBeforeHours: 5,
          maximumWorkingHoursPerDay: 10,
          minimumRestHoursBetweenShifts: 9,
          setupTablesPerServer: 4,
          compensationExemptLossRate: 0.03,
        };
      case "/equipment-issues":
        return {
          items: [
            {
              id: "issue",
              mealId: "meal",
              status: "COUNTED",
              countReportId: "count",
              lines: [
                {
                  id: "line-1",
                  quantity: 10,
                  compensationUnitPriceSnapshot: 30000,
                },
                {
                  id: "line-2",
                  quantity: 10,
                  compensationUnitPriceSnapshot: 0,
                },
                {
                  id: "line-3",
                  quantity: 10,
                  compensationUnitPriceSnapshot: 40000,
                },
              ],
            },
          ],
        };
      case "/equipment-issues/issue/count":
        return {
          confirmed: true,
          lines: [
            { issueLineId: "line-1", reason: "Hư khi thu hồi" },
            { issueLineId: "line-2", reason: "Hư khi thu hồi" },
            { issueLineId: "line-3", reason: "Thiếu khi trả" },
          ],
        };
      default:
        return { items: [] };
    }
  });
});

describe("loadRemoteState", () => {
  it("requests recipes only for branch managers", async () => {
    const staff = await loadFor(ROLE.Consultant);
    expect(staff.recipes).toEqual({});
    expect(request.mock.calls.map(([input]) => input.path)).not.toContain(
      "/dishes/dish/recipe"
    );

    const manager = await loadFor(ROLE.BranchManager);
    expect(manager.recipes).toEqual({ dish: [] });
  });

  it.each([ROLE.HrManager, ROLE.Storekeeper])(
    "loads current operating settings for %s without full business settings",
    async (role) => {
      const state = await loadFor(role);
      expect(state.businessSettings?.values).toMatchObject({
        staffArrivalBeforeHours: 5,
        maximumWorkingHoursPerDay: 10,
        minimumRestHoursBetweenShifts: 9,
        setupTablesPerServer: 4,
        compensationExemptLossRate: 0.03,
      });
      expect(request.mock.calls.map(([input]) => input.path)).not.toContain(
        "/business-settings"
      );
    }
  );

  it("keeps issued line prices including zero and does not repeat count notes", async () => {
    const state = await loadFor(ROLE.Storekeeper);
    expect(
      state.issues?.[0].lines.map((line) => line.compensationUnitPriceSnapshot)
    ).toEqual([30000, 0, 40000]);
    expect(state.countReports?.[0].note).toBe("Hư khi thu hồi; Thiếu khi trả");
  });
});
