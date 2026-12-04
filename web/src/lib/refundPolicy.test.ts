import { describe, expect, it } from "vitest";

import { refundPolicyRows, refundRateLabel } from "./refundPolicy";

describe("refundPolicyRows", () => {
  it("describes each tier window, longest notice first", () => {
    expect(
      refundPolicyRows([
        { minimumDays: 0, refundRate: 0 },
        { minimumDays: 30, refundRate: 1 },
        { minimumDays: 15, refundRate: 0.5 },
      ])
    ).toEqual([
      { window: "Còn ít nhất 30 ngày", refundRate: 1 },
      { window: "Còn từ 15 đến dưới 30 ngày", refundRate: 0.5 },
      { window: "Còn dưới 15 ngày", refundRate: 0 },
    ]);
  });

  it("follows the tiers the manager saves", () => {
    expect(
      refundPolicyRows([
        { minimumDays: 45, refundRate: 0.8 },
        { minimumDays: 7, refundRate: 0.25 },
        { minimumDays: 0, refundRate: 0 },
      ]).map((row) => row.window)
    ).toEqual([
      "Còn ít nhất 45 ngày",
      "Còn từ 7 đến dưới 45 ngày",
      "Còn dưới 7 ngày",
    ]);
  });

  it("covers every moment when the only tier starts at zero days", () => {
    expect(refundPolicyRows([{ minimumDays: 0, refundRate: 0.3 }])).toEqual([
      { window: "Mọi thời điểm trước giờ bắt đầu", refundRate: 0.3 },
    ]);
  });
});

describe("refundRateLabel", () => {
  it("names a zero refund and keeps fractional percents", () => {
    expect(refundRateLabel(0)).toBe("Không hoàn");
    expect(refundRateLabel(1)).toBe("100%");
    expect(refundRateLabel(0.125)).toBe("12,5%");
  });
});
