import { describe, expect, it } from "vitest";

import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import { STAFF_POSITION } from "@/constants/staffing";

import { toAssignmentInputs } from "./StaffingPanel";

const meal = {
  startsAt: "2026-11-20T23:00:00+07:00",
  endsAt: "2026-11-21T02:00:00+07:00",
};

const row = {
  staffPhone: "0900000000",
  position: STAFF_POSITION.Server,
  task: "",
  from: "20:00",
  to: "23:30",
};

describe("toAssignmentInputs", () => {
  it("keeps a pre-midnight shift on the staffing window start date", () => {
    expect(
      toAssignmentInputs(meal, [row], DEFAULT_BUSINESS_SETTINGS)[0]
    ).toMatchObject({
      startsAt: "2026-11-20T20:00:00+07:00",
      endsAt: "2026-11-20T23:30:00+07:00",
    });
  });

  it("rolls an overnight shift end into the next day", () => {
    expect(
      toAssignmentInputs(
        meal,
        [{ ...row, to: "02:00" }],
        DEFAULT_BUSINESS_SETTINGS
      )[0]
    ).toMatchObject({
      startsAt: "2026-11-20T20:00:00+07:00",
      endsAt: "2026-11-21T02:00:00+07:00",
    });
  });
});
