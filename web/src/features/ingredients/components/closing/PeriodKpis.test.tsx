import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";

import type { InventoryPeriodView } from "../../lib/useInventory";

import { PeriodKpis } from "./PeriodKpis";

const NOTE = "Số liệu kỳ này chưa chốt";

const period = (patch: Partial<InventoryPeriodView>) =>
  patch as InventoryPeriodView;

describe("PeriodKpis", () => {
  it("says once that the period is open and shows dashes", () => {
    render(<PeriodKpis period={null} announceUnclosed />);
    expect(screen.getByText(NOTE)).toBeInTheDocument();
    expect(screen.getAllByText("—")).toHaveLength(4);
    expect(screen.queryByText("Chưa chốt")).not.toBeInTheDocument();
  });

  it("adds no note when a banner already says so", () => {
    render(<PeriodKpis period={null} announceUnclosed={false} />);
    expect(screen.queryByText(NOTE)).not.toBeInTheDocument();
  });

  it("shows the figures of a closed period and marks only the missing one", () => {
    render(
      <PeriodKpis
        announceUnclosed={false}
        period={period({
          status: INVENTORY_PERIOD_STATUS.Closed,
          consumptionCost: 1000000,
          dishRevenue: 4000000,
          actualFoodCost: 0.25,
        })}
      />
    );
    expect(screen.getByText("1.000.000 đ")).toBeInTheDocument();
    expect(screen.getByText("—")).toBeInTheDocument();
    expect(screen.getByText("Chưa chốt")).toBeInTheDocument();
  });
});
