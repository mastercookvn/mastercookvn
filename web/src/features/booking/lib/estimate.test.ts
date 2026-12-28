import { describe, expect, it } from "vitest";

import { MENU_MODE } from "@/constants/booking";
import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import { formatDayMonthYear } from "@/lib/format";
import { lunarToSolar } from "@/lib/lunar";
import { NEW_BOOKING_MEAL, type BookingMeal } from "@/lib/demoStore";
import type { Dish, MenuSet } from "@/models/catalog";

import {
  contactErrors,
  estimateMeal,
  isHoliday,
  mealInfoErrors,
  mealInfoFieldErrors,
  mealMenuErrors,
  mealMenuWarnings,
} from "./estimate";

const dish = (id: string, price: number): Dish => ({
  id,
  name: id,
  category: "main",
  price,
  description: "",
});

const DISHES = [
  dish("goi", 320000),
  dish("chagio", 280000),
  dish("ga", 420000),
  dish("bo", 520000),
  dish("lauthai", 520000),
  dish("traicay", 150000),
];

const MENU_SETS: MenuSet[] = [
  {
    id: "sumvay",
    name: "Set Sum Vầy",
    description: "",
    dishIds: ["goi", "chagio", "ga", "traicay"],
    imageDishId: "ga",
  },
];

const catalog = { dishes: DISHES, menuSets: MENU_SETS, services: [] };
const TODAY = new Date("2026-11-29T09:00:00+07:00");

const meal = (patch: Partial<BookingMeal>): BookingMeal => ({
  ...NEW_BOOKING_MEAL,
  eventType: "Họp mặt",
  date: "20/12/2026",
  address: "12 Lê Lợi, Quận 1",
  setId: "sumvay",
  ...patch,
});

describe("booking estimate", () => {
  it("accepts a complete meal", () => {
    expect(mealInfoErrors(meal({}), TODAY, DEFAULT_BUSINESS_SETTINGS)).toEqual(
      []
    );
    expect(
      estimateMeal(meal({}), catalog, TODAY, DEFAULT_BUSINESS_SETTINGS).price
        ?.total
    ).toBeGreaterThan(0);
  });

  it("books between 3 and 90 days ahead (TS08, TS09)", () => {
    expect(
      mealInfoErrors(
        meal({ date: "30/11/2026" }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toEqual([expect.stringContaining("ít nhất 3 ngày")]);
    expect(
      mealInfoErrors(
        meal({ date: "15/03/2027" }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toEqual([expect.stringContaining("tối đa 90 ngày")]);
  });

  it("needs the end after the start and set-up tables within the serving tables", () => {
    expect(
      mealInfoErrors(
        meal({ startTime: "14:00", endTime: "11:00" }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toContain("Giờ kết thúc phải sau giờ bắt đầu.");
    expect(
      mealInfoErrors(
        meal({ servingTables: 5, setupTables: 6 }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toContain("Số bàn bố trí không vượt số bàn ăn.");
  });

  it("asks only for the date while it is missing", () => {
    expect(
      mealInfoFieldErrors(meal({ date: "" }), TODAY, DEFAULT_BUSINESS_SETTINGS)
    ).toEqual({ date: "Chọn ngày tổ chức." });
  });

  it("points at the time that was typed wrong, not at the date", () => {
    expect(
      mealInfoFieldErrors(
        meal({ startTime: "25:00", endTime: "17:9" }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toEqual({
      startTime: "Nhập giờ bắt đầu dạng giờ:phút, ví dụ 17:30.",
      endTime: "Nhập giờ kết thúc dạng giờ:phút, ví dụ 20:30.",
    });
  });

  it("accepts a small meal without set-up tables or servers", () => {
    expect(
      mealInfoErrors(
        meal({ servingTables: 1, setupTables: 0 }),
        TODAY,
        DEFAULT_BUSINESS_SETTINGS
      )
    ).toEqual([]);
  });

  it("requires an address and an event type", () => {
    const errors = mealInfoErrors(
      meal({ address: " ", eventType: "" }),
      TODAY,
      DEFAULT_BUSINESS_SETTINGS
    );
    expect(errors).toContain("Nhập loại tiệc.");
    expect(errors).toContain("Vui lòng nhập địa chỉ.");
  });

  it("only warns below the recommended dish count (TS01)", () => {
    const custom = meal({ mode: MENU_MODE.Custom, dishIds: ["goi"] });
    expect(mealMenuErrors(custom, catalog)).toEqual([]);
    expect(mealMenuWarnings(custom, DEFAULT_BUSINESS_SETTINGS)).toHaveLength(1);
    expect(
      estimateMeal(custom, catalog, TODAY, DEFAULT_BUSINESS_SETTINGS).price
    ).not.toBeNull();
  });

  it("rejects an empty custom menu", () => {
    expect(
      mealMenuErrors(meal({ mode: MENU_MODE.Custom, dishIds: [] }), catalog)
    ).toEqual(["Chọn ít nhất một món."]);
  });

  it("flags a draft dish missing from the catalog even with another valid dish", () => {
    const draft = meal({ mode: MENU_MODE.Custom, dishIds: ["goi", "missing"] });
    expect(mealMenuErrors(draft, catalog).join(" ")).toContain(
      "Món không còn trong danh mục"
    );
    expect(
      mealMenuErrors(
        { ...draft, dishNames: { missing: "Súp cua" } },
        catalog
      ).join(" ")
    ).toContain("Súp cua (không còn trong danh mục)");
  });

  it("prices by the standard table, not by guests", () => {
    const set = estimateMeal(
      meal({ servingTables: 10 }),
      catalog,
      TODAY,
      DEFAULT_BUSINESS_SETTINGS
    );
    expect(set.price?.dishAmount).toBe((320 + 280 + 420 + 150) * 1000 * 10);
  });

  it("validates the contact phone", () => {
    expect(
      contactErrors({ name: "Mai", phone: "0903 123 456", note: "" })
    ).toEqual({ name: null, phone: null });
    expect(contactErrors({ name: "", phone: "123", note: "" })).toEqual({
      name: "Vui lòng nhập họ tên.",
      phone: "Số di động gồm 10 số, bắt đầu bằng 03, 05, 07, 08, 09.",
    });
  });

  it("rejects a set that is no longer served", () => {
    const stopped = {
      ...catalog,
      menuSets: MENU_SETS.map((set) => ({ ...set, active: false })),
    };
    expect(
      mealMenuErrors(meal({ mode: MENU_MODE.Set, setId: "sumvay" }), stopped)
    ).toEqual(["Set Sum Vầy đang tạm ngưng, hãy chọn set khác."]);
  });

  it("knows solar and lunar holidays", () => {
    const tet = lunarToSolar(1, 1, 2027);
    expect(isHoliday("30/04/2027")).toBe(true);
    expect(tet && isHoliday(formatDayMonthYear(tet))).toBe(true);
    expect(isHoliday("15/06/2027")).toBe(false);
  });
});
