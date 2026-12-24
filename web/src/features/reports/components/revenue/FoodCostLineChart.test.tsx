import { render } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { FoodCostLineChart } from "./FoodCostLineChart";

vi.mock("@/hooks/useBusinessSettings", () => ({
  useBusinessSettings: () => ({ targetFoodCost: 0.6 }),
}));

describe("FoodCostLineChart", () => {
  it("keeps data outside 30–40% and the configured target inside the chart", () => {
    const { container } = render(
      <FoodCostLineChart
        months={[0, 0.2, 0.9, 1.2].map((foodCost, index) => ({
          month: `0${index + 1}/2026`,
          foodCost,
          dishRevenue: 100000,
          consumptionCost: 0,
          margin: 0,
        }))}
      />
    );
    for (const point of container.querySelectorAll("circle")) {
      expect(Number(point.getAttribute("cy"))).toBeGreaterThan(10);
      expect(Number(point.getAttribute("cy"))).toBeLessThan(156);
    }
    const target = container.querySelector("line")!;
    expect(Number(target.getAttribute("y1"))).toBeGreaterThan(10);
    expect(Number(target.getAttribute("y1"))).toBeLessThan(156);
  });
});
