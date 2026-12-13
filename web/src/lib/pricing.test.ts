import { describe, expect, it } from "vitest";

import { recipeCost, suggestedDishPrice } from "./pricing";

describe("dish pricing from recipe (BR04)", () => {
  const prices = [
    { name: "Gà ta nguyên con", price: 115000 },
    { name: "Sả, lá chanh, gừng", price: 25000 },
  ];
  const recipe = [
    { ingredient: "Gà ta nguyên con", quantity: 1.2 },
    { ingredient: "Sả, lá chanh, gừng", quantity: 0.2 },
  ];

  it("sums quantity × current ingredient price", () => {
    expect(recipeCost(recipe, prices)).toBe(143000);
  });

  it("counts an ingredient missing from the catalog as 0", () => {
    expect(recipeCost([{ ingredient: "Nấm", quantity: 1 }], prices)).toBe(0);
  });

  it("divides cost by the current food cost target and rounding unit", () => {
    expect(
      suggestedDishPrice(143000, {
        targetFoodCost: 0.35,
        moneyRoundingUnit: 500,
      })
    ).toBe(408500);
    expect(
      suggestedDishPrice(143000, {
        targetFoodCost: 0.4,
        moneyRoundingUnit: 1000,
      })
    ).toBe(358000);
  });
});
