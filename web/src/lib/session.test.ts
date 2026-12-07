import { describe, expect, it } from "vitest";

import { sessionFromAccount } from "./session";

describe("sessionFromAccount", () => {
  it("opens a customer session for an account with only the customer role", () => {
    expect(
      sessionFromAccount({
        displayName: "Lan",
        phone: "0901234567",
        roles: ["CUSTOMER"],
      })
    ).toEqual({ kind: "customer", name: "Lan", phone: "0901234567" });
  });

  it("opens a staff session with the staff roles only", () => {
    expect(
      sessionFromAccount({
        displayName: "Minh",
        phone: "0907654321",
        roles: ["CUSTOMER", "ACCOUNTANT", "STOREKEEPER"],
      })
    ).toEqual({
      kind: "staff",
      name: "Minh",
      phone: "0907654321",
      roles: ["ACCOUNTANT", "STOREKEEPER"],
    });
  });
});
