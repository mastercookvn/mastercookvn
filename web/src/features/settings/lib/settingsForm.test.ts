import { describe, expect, it } from "vitest";

import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";

import {
  fromSettingsForm,
  settingsFormSchema,
  toSettingsForm,
  type SettingsFormValues,
} from "./settingsForm";

const form = (patch: Partial<SettingsFormValues> = {}): SettingsFormValues => ({
  ...toSettingsForm(DEFAULT_BUSINESS_SETTINGS),
  ...patch,
});

const issuePaths = (values: SettingsFormValues) => {
  const result = settingsFormSchema.safeParse(values);
  return result.success
    ? []
    : result.error.issues.map((issue) => issue.path.join("."));
};

describe("settings form", () => {
  it("shows ratios as percents and saves them back unchanged", () => {
    const values = toSettingsForm(DEFAULT_BUSINESS_SETTINGS);
    expect(values.minimumDepositRate).toBe(50);
    expect(values.compensationExemptLossRate).toBe(1);
    expect(values.depositRefundTiers[1]).toEqual({
      minimumDays: 15,
      refundPercent: 50,
    });
    expect(fromSettingsForm(values)).toEqual(DEFAULT_BUSINESS_SETTINGS);
  });

  it("accepts the standard values", () => {
    expect(issuePaths(form())).toEqual([]);
  });

  it("keeps the deposit range inside 50% to 100%", () => {
    expect(issuePaths(form({ minimumDepositRate: 40 }))).toContain(
      "minimumDepositRate"
    );
    expect(
      issuePaths(form({ minimumDepositRate: 80, maximumDepositRate: 70 }))
    ).toEqual(["maximumDepositRate"]);
  });

  it("needs the latest booking day after the earliest", () => {
    expect(
      issuePaths(
        form({ minimumAdvanceBookingDays: 10, maximumAdvanceBookingDays: 5 })
      )
    ).toEqual(["maximumAdvanceBookingDays"]);
  });

  it("rejects refund tiers that are duplicated, rising or miss day zero", () => {
    expect(
      issuePaths(
        form({
          depositRefundTiers: [
            { minimumDays: 30, refundPercent: 50 },
            { minimumDays: 30, refundPercent: 50 },
            { minimumDays: 10, refundPercent: 80 },
          ],
        })
      )
    ).toEqual([
      "depositRefundTiers.1.minimumDays",
      "depositRefundTiers.2.refundPercent",
      "depositRefundTiers",
    ]);
  });

  it("rejects fractions where whole numbers are expected", () => {
    expect(issuePaths(form({ temporaryHoldHours: 1.5 }))).toEqual([
      "temporaryHoldHours",
    ]);
  });
});
