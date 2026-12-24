import { describe, expect, it } from "vitest";

import { placeLabel } from "./places";

describe("placeLabel", () => {
  it("joins the parts once, house number with its street", () => {
    expect(
      placeLabel({
        properties: {
          name: "Chợ Bến Thành",
          housenumber: "1",
          street: "Lê Lợi",
          district: "Quận 1",
          city: "Thành phố Hồ Chí Minh",
          state: "Thành phố Hồ Chí Minh",
        },
      })
    ).toBe("Chợ Bến Thành, 1 Lê Lợi, Quận 1, Thành phố Hồ Chí Minh");
  });
});
