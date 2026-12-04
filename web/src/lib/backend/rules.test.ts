import { describe, expect, it } from "vitest";

import { EQUIPMENT_BASIS } from "@/constants/equipment";
import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import { STAFF_POSITION } from "@/constants/staffing";

import {
  addHours,
  calculateCancellation,
  calculateMealPrice,
  countLineProblem,
  daysBetween,
  deliveryFeeFor,
  equipmentDemand,
  formatInstant,
  roundMoney,
  splitByWeight,
  suggestedStaff,
  toInstant,
  withinLossThreshold,
} from "./rules";

const settings = DEFAULT_BUSINESS_SETTINGS;

describe("time", () => {
  it("reads a Vietnam date and time", () => {
    expect(toInstant("20/11/2026", "11:00")).toBe("2026-11-20T11:00:00+07:00");
    expect(toInstant("31/02/2026", "11:00")).toBeNull();
  });

  it("adds hours and formats in Vietnam time", () => {
    const start = "2026-11-20T23:00:00+07:00";
    expect(formatInstant(addHours(start, 3))).toBe("21/11/2026 02:00");
  });

  it("counts whole days", () => {
    expect(
      daysBetween("2026-11-01T11:00:00+07:00", "2026-11-21T11:00:00+07:00")
    ).toBe(20);
  });
});

describe("pricing", () => {
  it("rounds to the nearest 500, a half up", () => {
    expect(roundMoney(1249, settings)).toBe(1000);
    expect(roundMoney(1250, settings)).toBe(1500);
  });

  it("charges delivery only past the free radius", () => {
    expect(deliveryFeeFor(8, settings)).toBe(0);
    expect(deliveryFeeFor(14, settings)).toBe(60000);
    expect(deliveryFeeFor(null, settings)).toBe(0);
  });

  it("prices per standard table regardless of guests", () => {
    const price = calculateMealPrice({
      dishes: [100000, 120000, 140000, 160000, 180000, 200000].map(
        (unitPrice) => ({ unitPrice })
      ),
      servingTables: 20,
      services: [{ unitPrice: 2000000, quantity: 1 }],
      distanceKm: 14,
      surcharge: 0,
      settings,
    });
    expect(price.dishAmount).toBe(18000000);
    expect(price.deliveryFee).toBe(60000);
    expect(price.total).toBe(
      roundMoney((18000000 + 2000000 + 60000) * 1.08, settings)
    );
  });
});

describe("current settings", () => {
  it("follows the rounding unit and delivery fee the manager saves", () => {
    const changed = {
      ...settings,
      moneyRoundingUnit: 1000,
      freeDeliveryRadiusKm: 5,
      deliveryFeePerKm: 20000,
    };
    expect(roundMoney(1499, changed)).toBe(1000);
    expect(roundMoney(1500, changed)).toBe(2000);
    expect(deliveryFeeFor(8, changed)).toBe(60000);
  });

  it("refunds by the saved tiers", () => {
    const changed = {
      ...settings,
      depositRefundTiers: [
        { minimumDays: 10, refundRate: 0.8 },
        { minimumDays: 0, refundRate: 0.2 },
      ],
    };
    expect(
      calculateCancellation({
        mealValue: 10000000,
        paid: 5000000,
        daysLeft: 12,
        noShow: false,
        settings: changed,
      }).refund
    ).toBe(4000000);
    expect(
      calculateCancellation({
        mealValue: 10000000,
        paid: 5000000,
        daysLeft: 3,
        noShow: false,
        settings: changed,
      }).refund
    ).toBe(1000000);
  });
});

describe("resources", () => {
  it("counts per-person equipment by serving tables × 10 with the default reserve", () => {
    const plate = { basis: EQUIPMENT_BASIS.Person, rate: 1, reserve: null };
    expect(
      equipmentDemand(plate, { servingTables: 22, setupTables: 10 }, settings)
    ).toBe(242);
  });

  it("keeps an explicit zero reserve", () => {
    const table = { basis: EQUIPMENT_BASIS.SetupTable, rate: 1, reserve: 0 };
    expect(
      equipmentDemand(table, { servingTables: 30, setupTables: 10 }, settings)
    ).toBe(10);
  });

  it("suggests no servers or drivers when nothing is set up", () => {
    expect(
      suggestedStaff({ servingTables: 2, setupTables: 0 }, settings)
    ).toEqual({
      [STAFF_POSITION.Server]: 0,
      [STAFF_POSITION.Cook]: 2,
      [STAFF_POSITION.Driver]: 0,
      [STAFF_POSITION.Counter]: 0,
    });
  });

  it("suggests staff by TS22–TS24", () => {
    expect(
      suggestedStaff({ servingTables: 30, setupTables: 10 }, settings)
    ).toEqual({
      [STAFF_POSITION.Server]: 4,
      [STAFF_POSITION.Cook]: 6,
      [STAFF_POSITION.Driver]: 2,
      [STAFF_POSITION.Counter]: 0,
    });
  });
});

describe("money", () => {
  it("refunds half the deposit 20 days ahead", () => {
    expect(
      calculateCancellation({
        mealValue: 11000000,
        paid: 5500000,
        daysLeft: 20,
        noShow: false,
        settings,
      })
    ).toMatchObject({ refund: 2750000, retained: 2750000 });
  });

  it("refunds prepayment beyond the deposit in full", () => {
    expect(
      calculateCancellation({
        mealValue: 10000000,
        paid: 8000000,
        daysLeft: 5,
        noShow: false,
        settings,
      })
    ).toMatchObject({ basis: 5000000, refund: 3000000 });
  });

  it("keeps the deposit when the customer does not show up", () => {
    expect(
      calculateCancellation({
        mealValue: 10000000,
        paid: 5000000,
        daysLeft: 40,
        noShow: true,
        settings,
      }).refund
    ).toBe(0);
  });

  it("splits a deposit by meal value", () => {
    expect(
      splitByWeight(16500000, [
        { mealId: "B01", weight: 22000000 },
        { mealId: "B02", weight: 11000000 },
      ])
    ).toEqual([
      { mealId: "B01", amount: 11000000 },
      { mealId: "B02", amount: 5500000 },
    ]);
  });
});

describe("count", () => {
  const line = {
    equipmentName: "Đĩa",
    issued: 242,
    good: 239,
    damaged: 2,
    lost: 1,
    customerLiable: 3,
    compensationPrice: 50000,
  };

  it("charges past the 1% loss threshold", () => {
    expect(withinLossThreshold(line, settings)).toBe(false);
    expect(countLineProblem(line, settings)).toBeNull();
  });

  it("waives compensation within the threshold", () => {
    const small = {
      ...line,
      good: 240,
      damaged: 1,
      lost: 1,
      customerLiable: 2,
    };
    expect(withinLossThreshold(small, settings)).toBe(true);
    expect(countLineProblem(small, settings)).not.toBeNull();
  });
});
