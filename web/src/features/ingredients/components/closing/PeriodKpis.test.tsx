import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { INVENTORY_PERIOD_STATUS } from "@/constants/statuses";

import type { InventoryPeriodView } from "../../lib/useInventory";

import { PeriodKpis } from "./PeriodKpis";

const period = (patch: Partial<InventoryPeriodView>) =>
  patch as InventoryPeriodView;

describe("PeriodKpis", () => {
  it("keeps every figure of an open period empty", () => {
    render(<PeriodKpis period={period({ consumptionCost: 1000000 })} />);
    expect(screen.getAllByText("—")).toHaveLength(3);
    expect(screen.getByText("Có sau khi chốt kỳ")).toBeInTheDocument();
  });

  it("reads consumption over dish revenue as the food cost once closed", () => {
    render(
      <PeriodKpis
        period={period({
          status: INVENTORY_PERIOD_STATUS.Closed,
          consumptionCost: 1000000,
          dishRevenue: 4000000,
          actualFoodCost: 0.25,
          ingredientProfit: 3000000,
        })}
      />
    );
    expect(screen.getByText("1.000.000 đ")).toBeInTheDocument();
    expect(screen.getByText("4.000.000 đ")).toBeInTheDocument();
    expect(screen.getByText("25%")).toBeInTheDocument();
    expect(
      screen.getByText("Lãi theo nguyên liệu 3.000.000 đ, chưa trừ lương")
    ).toBeInTheDocument();
  });

  it("says the food cost is undetermined when there was no dish revenue", () => {
    render(
      <PeriodKpis
        period={period({
          status: INVENTORY_PERIOD_STATUS.Closed,
          consumptionCost: 1000000,
          dishRevenue: 0,
        })}
      />
    );
    expect(screen.getByText("Chưa xác định")).toBeInTheDocument();
  });
});
