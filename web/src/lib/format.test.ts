import { describe, expect, it } from "vitest";

import {
  formatDecimal,
  formatDayMonthYear,
  formatDuration,
  formatMoney,
  formatPercent,
  formatWeekdayDate,
  fromIsoDate,
  maskTime,
  normalizeTime,
  parseDayMonthYear,
  stepTime,
  toIsoDate,
} from "./format";

describe("format", () => {
  it("formats money as whole dong", () => {
    expect(formatMoney(96444000)).toBe("96.444.000 đ");
    expect(formatMoney(0)).toBe("0 đ");
    expect(formatMoney(1234.6)).toBe("1.235 đ");
  });

  it("uses a decimal comma", () => {
    expect(formatPercent(0.3669)).toBe("36,7%");
    expect(formatPercent(0.08, 0)).toBe("8%");
    expect(formatDecimal(1.2)).toBe("1,2");
  });

  it("round-trips dd/MM/yyyy and rejects days that do not exist", () => {
    const date = parseDayMonthYear("14/12/2026");
    expect(date && formatDayMonthYear(date)).toBe("14/12/2026");
    expect(date && formatWeekdayDate(date)).toBe("Thứ hai, 14/12/2026");
    expect(parseDayMonthYear("31/02/2026")).toBeNull();
    expect(parseDayMonthYear("2026-12-14")).toBeNull();
  });

  it("converts dd/MM/yyyy to and from the API date format", () => {
    expect(toIsoDate("4/1/2027")).toBe("2027-01-04");
    expect(fromIsoDate("2027-01-04")).toBe("04/01/2027");
    expect(toIsoDate("31/02/2026")).toBeNull();
    expect(fromIsoDate("2026-02-31")).toBeNull();
    expect(fromIsoDate("04/01/2027")).toBeNull();
  });

  it("masks typed digits into hours and minutes", () => {
    expect(maskTime("1730")).toBe("17:30");
    expect(maskTime("173")).toBe("17:3");
    expect(maskTime("9")).toBe("09");
    expect(maskTime("930")).toBe("09:30");
    expect(maskTime("1:3")).toBe("01:3");
    expect(maskTime("17h30x")).toBe("17:30");
    expect(maskTime("")).toBe("");
  });

  it("completes a typed time or rejects one that is not a time of day", () => {
    expect(normalizeTime("9")).toBe("09:00");
    expect(normalizeTime("17")).toBe("17:00");
    expect(normalizeTime("17:3")).toBe("17:30");
    expect(normalizeTime("07:05")).toBe("07:05");
    expect(normalizeTime("24:00")).toBeNull();
    expect(normalizeTime("17:75")).toBeNull();
    expect(normalizeTime("")).toBeNull();
  });

  it("steps a time onto the grid and around midnight", () => {
    expect(stepTime("17:30", 15, 1)).toBe("17:45");
    expect(stepTime("17:32", 15, 1)).toBe("17:45");
    expect(stepTime("17:32", 15, -1)).toBe("17:30");
    expect(stepTime("23:50", 15, 1)).toBe("00:00");
    expect(stepTime("00:00", 15, -1)).toBe("23:45");
  });

  it("describes how long a meal lasts", () => {
    expect(formatDuration("17:30", "20:30")).toBe("3 giờ");
    expect(formatDuration("17:30", "18:15")).toBe("45 phút");
    expect(formatDuration("17:00", "20:30")).toBe("3 giờ 30 phút");
    expect(formatDuration("20:30", "17:30")).toBeNull();
  });
});
