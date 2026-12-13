import { describe, expect, it } from "vitest";

import {
  firstDayOf,
  formatMonth,
  formatQuantity,
  isMonth,
  lastDayOf,
  monthOf,
  parseQuantity,
  previousMonth,
  shiftMonth,
} from "./inventoryMonth";

describe("inventory months", () => {
  it("formats a date as an API month", () => {
    expect(monthOf(new Date(2026, 0, 31))).toBe("2026-01");
  });

  it("shifts across years", () => {
    expect(previousMonth("2026-01")).toBe("2025-12");
    expect(shiftMonth("2026-12", 1)).toBe("2027-01");
  });

  it("shows months as MM/yyyy", () => {
    expect(formatMonth("2026-11")).toBe("11/2026");
  });

  it("bounds a month by its first and last day", () => {
    expect(firstDayOf("2026-02")).toBe("2026-02-01");
    expect(lastDayOf("2026-02")).toBe("2026-02-28");
    expect(lastDayOf("2028-02")).toBe("2028-02-29");
    expect(lastDayOf("2026-12")).toBe("2026-12-31");
  });

  it("accepts only yyyy-MM", () => {
    expect(isMonth("2026-11")).toBe(true);
    expect(isMonth("2026-13")).toBe(false);
    expect(isMonth("11/2026")).toBe(false);
    expect(isMonth(null)).toBe(false);
  });
});

describe("parseQuantity", () => {
  it("reads a comma or dot decimal", () => {
    expect(parseQuantity("1,5")).toBe(1.5);
    expect(parseQuantity("2.25")).toBe(2.25);
    expect(parseQuantity("0")).toBe(0);
  });

  it("rejects empty, negative and malformed text", () => {
    expect(parseQuantity("")).toBeNull();
    expect(parseQuantity("-1")).toBeNull();
    expect(parseQuantity("1,2,3")).toBeNull();
    expect(parseQuantity("1.1234567")).toBeNull();
  });

  it("round-trips through formatQuantity", () => {
    expect(parseQuantity(formatQuantity(3.75))).toBe(3.75);
  });
});
