import { describe, expect, it } from "vitest";

import type { CatalogDish, MenuSet, Service } from "@/models/catalog";

import { SEARCH_GROUP, searchSite, siteSearchEntries } from "./siteSearch";

const dish = (id: string, name: string, active = true): CatalogDish => ({
  id,
  name,
  category: "main",
  price: 100000,
  description: "",
  active,
});

const DISHES = [
  dish("d1", "Gà nướng muối ớt"),
  dish("d2", "Gỏi gà xé phay"),
  dish("d3", "Bò lúc lắc"),
  dish("d4", "Gà hấp lá chanh", false),
];
const SETS: MenuSet[] = [
  {
    id: "s1",
    name: "Set Sum Vầy",
    suitableFor: "Họp mặt gia đình",
    description: "",
    dishIds: ["d1", "d3"],
    imageDishId: "d1",
  },
];
const SERVICES: Service[] = [
  {
    id: "v1",
    name: "Trang trí bàn tiệc",
    unit: "bàn",
    price: 50000,
    description: "Hoa tươi và khăn trải",
  },
];

const entries = siteSearchEntries({
  dishes: DISHES,
  menuSets: SETS,
  services: SERVICES,
});

describe("searchSite", () => {
  it("finds dishes without tone marks, title starts first, skipping stopped dishes", () => {
    const [dishes] = searchSite(entries, "ga", 4);

    expect(dishes.group).toBe(SEARCH_GROUP.Dish);
    expect(dishes.entries.map((entry) => entry.title)).toEqual([
      "Gà nướng muối ớt",
      "Gỏi gà xé phay",
    ]);
  });

  it("finds a set by a dish inside it and links to its card", () => {
    const groups = searchSite(entries, "bò lúc lắc", 4);
    const sets = groups.find((group) => group.group === SEARCH_GROUP.MenuSet);

    expect(sets?.entries[0]).toMatchObject({
      title: "Set Sum Vầy",
      href: "/menu?tab=sets#set-s1",
      anchor: "set-s1",
      price: 200000,
    });
  });

  it("finds policies by what customers call them", () => {
    const groups = searchSite(entries, "huy tiec", 4);

    expect(groups.map((group) => group.group)).toEqual([SEARCH_GROUP.Info]);
    expect(groups[0].entries[0].href).toBe("/services#policy-refund");
  });

  it("links to the full list when a group has more than it shows", () => {
    const [dishes] = searchSite(entries, "ga", 1);

    expect(dishes).toMatchObject({
      total: 2,
      moreHref: "/menu?tab=dishes&q=ga",
    });
  });

  it("returns nothing for an empty query", () => {
    expect(searchSite(entries, "  ", 4)).toEqual([]);
  });
});
