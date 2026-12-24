import { describe, expect, it } from "vitest";

import { unitName } from "./inventory";

describe("unitName", () => {
  it.each([
    ["g", "gam"],
    ["kg", "kilôgam"],
    ["ml", "mililít"],
    ["l", "lít"],
    ["piece", "cái"],
    ["quả", "quả"],
    [undefined, ""],
  ])("shows %s as %s", (stored, shown) => {
    expect(unitName(stored)).toBe(shown);
  });
});
