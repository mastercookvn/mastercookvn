import { describe, expect, it } from "vitest";

import { normalizeCountInput } from "./count";

describe("normalizeCountInput", () => {
  it("removes leading zeroes from a count", () => {
    expect(normalizeCountInput("005")).toBe(5);
  });

  it("returns zero while the field is empty or contains only zeroes", () => {
    expect(normalizeCountInput("")).toBe(0);
    expect(normalizeCountInput("000")).toBe(0);
  });
});
