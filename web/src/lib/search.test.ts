import { describe, expect, it } from "vitest";

import { foldText, highlightParts, matchesSearch } from "./search";

describe("search", () => {
  it("folds Vietnamese tone marks and đ, keeping the length", () => {
    expect(foldText("Gà Nướng Đặc Biệt")).toBe("ga nuong dac biet");
    expect(foldText("Lẩu thái")).toHaveLength("Lẩu thái".length);
  });

  it("matches every word in any field and order", () => {
    expect(matchesSearch("nuong ga", ["Gà nướng muối ớt"])).toBe(true);
    expect(matchesSearch("lẩu", ["Set A", "Lẩu thái hải sản"])).toBe(true);
    expect(matchesSearch("ga bo", ["Gà nướng"])).toBe(false);
    expect(matchesSearch("  ", ["Gà nướng"])).toBe(true);
  });

  it("marks the matched runs of the original text", () => {
    expect(highlightParts("Gà nướng", "nuong")).toEqual([
      { text: "Gà ", match: false },
      { text: "nướng", match: true },
    ]);
    expect(highlightParts("Gà", "")).toEqual([{ text: "Gà", match: false }]);
  });
});
