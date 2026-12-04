import { describe, expect, it } from "vitest";

import {
  proposedIngredientPrice,
  recipeCost,
  suggestedDishPrice,
} from "./pricing";

describe("pricing", () => {
  it("BR05: proposed price per ingredient", () => {
    const price = proposedIngredientPrice([
      { quantity: 100, price: 112000, daysBeforeMonthStart: 25 },
      { quantity: 100, price: 115000, daysBeforeMonthStart: 15 },
      { quantity: 100, price: 119000, daysBeforeMonthStart: 5 },
    ]);

    expect(Math.round(price ?? 0)).toBe(115700);
  });

  it("BR05: weights follow the 10-day window, not the order of purchases", () => {
    const price = proposedIngredientPrice([
      { quantity: 100, price: 100000, daysBeforeMonthStart: 2 },
      { quantity: 100, price: 100000, daysBeforeMonthStart: 4 },
      { quantity: 100, price: 100000, daysBeforeMonthStart: 6 },
      { quantity: 100, price: 130000, daysBeforeMonthStart: 28 },
    ]);

    expect(Math.round(price ?? 0)).toBe(106000);
  });

  it("BR05: no purchase in the last 30 days keeps the price", () => {
    expect(
      proposedIngredientPrice([
        { quantity: 100, price: 100000, daysBeforeMonthStart: 31 },
      ])
    ).toBeNull();
  });
});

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
