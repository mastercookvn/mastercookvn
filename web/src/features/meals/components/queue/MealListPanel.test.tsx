import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { ROLE } from "@/constants/roles";
import { MEAL_STATUS } from "@/constants/statuses";
import type { Meal } from "@/lib/backend/types";

import { MealListPanel } from "./MealListPanel";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

const operationMeals = vi.hoisted(() => vi.fn<() => Meal[]>());
vi.mock("../../lib/operationMeals", () => ({
  useOperationMeals: operationMeals,
}));

const meal = (id: string, status: Meal["status"]) =>
  ({
    id,
    status,
    name: `Bữa ${id}`,
    address: "",
    startsAt: "2026-12-30T10:00:00+07:00",
    endsAt: "2026-12-30T14:00:00+07:00",
    servingTables: 10,
  }) as Meal;

describe("MealListPanel", () => {
  it("lists meals still to run and opens the tab the storekeeper needs", async () => {
    operationMeals.mockReturnValue([
      meal("counting", MEAL_STATUS.AwaitingCount),
      meal("done", MEAL_STATUS.Completed),
    ]);
    render(<MealListPanel roles={[ROLE.Storekeeper]} />);

    expect(screen.queryByText("Bữa done")).not.toBeInTheDocument();
    await userEvent.click(screen.getByText("Kiểm đếm dụng cụ"));
    expect(push).toHaveBeenCalledWith("/admin/meals/counting?tab=count");
  });
});
