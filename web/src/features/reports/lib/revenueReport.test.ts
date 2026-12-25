import { describe, expect, it } from "vitest";

import { monthOptions } from "./revenueReport";

describe("monthOptions", () => {
  it("lists complete months, newest first, across the year boundary", () => {
    const options = monthOptions(new Date(2027, 0, 31));

    expect(options.slice(0, 3)).toEqual([
      { value: "2027-01", label: "01/2027" },
      { value: "2026-12", label: "12/2026" },
      { value: "2026-11", label: "11/2026" },
    ]);
    expect(options.every(({ value }) => /^\d{4}-\d{2}$/.test(value))).toBe(
      true
    );
  });
});
