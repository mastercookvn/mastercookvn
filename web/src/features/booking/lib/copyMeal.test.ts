import { describe, expect, it } from "vitest";

import { MENU_MODE } from "@/constants/booking";
import { NEW_BOOKING_MEAL, type BookingMeal } from "@/lib/demoStore";

import { copyMeal } from "./copyMeal";

const previous: BookingMeal = {
  ...NEW_BOOKING_MEAL,
  name: "Tiệc nhà trai",
  eventType: "Cưới hỏi",
  date: "20/12/2026",
  address: "12 Lê Lợi, Quận 1",
  servingTables: 2,
  setupTables: 0,
  mode: MENU_MODE.Custom,
  dishIds: ["goi", "lau"],
  services: [{ serviceId: "mc", quantity: 1 }],
};

describe("copyMeal", () => {
  it("copies everything but the date of the meal being filled", () => {
    const copied = copyMeal(previous, { date: "21/12/2026" });
    expect(copied).toEqual({ ...previous, date: "21/12/2026" });
  });

  it("does not share menu or service lists with the source", () => {
    const copied = copyMeal(previous, { date: "" });
    expect(copied.dishIds).not.toBe(previous.dishIds);
    expect(copied.services[0]).not.toBe(previous.services[0]);
  });
});
