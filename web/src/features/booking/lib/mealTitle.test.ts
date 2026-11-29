import { describe, expect, it } from "vitest";

import { NEW_BOOKING_MEAL } from "@/lib/demoStore";

import { mealTitle, mealWhen } from "./mealTitle";

const meal = { ...NEW_BOOKING_MEAL, date: "20/12/2026" };

describe("mealTitle", () => {
  it("uses the meal name, then the fallback", () => {
    expect(mealTitle({ ...meal, name: "Tiệc nhà gái" }, "Bữa 1")).toBe(
      "Tiệc nhà gái"
    );
    expect(mealTitle({ ...meal, name: " " }, "Bữa 2")).toBe("Bữa 2");
  });

  it("shows the date and serving hours", () => {
    expect(mealWhen(meal)).toBe("20/12/2026 · 17:30–20:30");
    expect(mealWhen({ ...meal, date: "" })).toBe("");
  });
});
