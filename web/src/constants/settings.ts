import type { components } from "@/lib/api/schema";

/** Current values of TS01–TS29, shaped like the API's BusinessSettingsInput. */
export type BusinessSettings = components["schemas"]["BusinessSettingsInput"];

export type RefundTier = components["schemas"]["RefundTier"];

/**
 * Standard values from docs system-parameters. They only seed a new branch;
 * screens and rules read the current values the manager saves (UC-DM-07).
 */
export const DEFAULT_BUSINESS_SETTINGS: BusinessSettings = {
  targetFoodCost: 0.35,
  taxRate: 0.08,
  holidaySurchargeRate: 0.1,
  tetSurchargeRate: 0.2,
  recommendedDishCount: 6,
  minimumDepositRate: 0.5,
  maximumDepositRate: 1,
  defaultEquipmentReserveRate: 0.1,
  quotationValidityDays: 7,
  temporaryHoldHours: 24,
  qrValidityMinutes: 15,
  minimumAdvanceBookingDays: 3,
  maximumAdvanceBookingDays: 90,
  minimumServingTables: 1,
  dishChangeDeadlineDays: 5,
  tableChangeDeadlineDays: 3,
  maximumTableReductionRate: 0.15,
  depositRefundTiers: [
    { minimumDays: 30, refundRate: 1 },
    { minimumDays: 15, refundRate: 0.5 },
    { minimumDays: 0, refundRate: 0 },
  ],
  freeDeliveryRadiusKm: 10,
  deliveryFeePerKm: 15000,
  referenceRadiusKm: 20,
  staffArrivalBeforeHours: 3,
  equipmentCleaningBufferHours: 12,
  maximumWorkingHoursPerDay: 12,
  minimumRestHoursBetweenShifts: 8,
  setupTablesPerServer: 3,
  servingTablesPerCook: 5,
  minimumCooks: 2,
  driversPerTenTables: 2,
  compensationExemptLossRate: 0.01,
  moneyRoundingUnit: 500,
  maximumFailedLoginAttempts: 5,
};

/** Fixed rules of the specification, not managed parameters. */
export const BUSINESS_RULES = {
  /** A standard table seats 10 guests. */
  guestsPerStandardTable: 10,
  /** BR09: adding more than 3 tables in one addendum asks for an extra deposit. */
  extraDepositTableThreshold: 3,
  extraDepositRate: 0.5,
} as const;

/** TS14: the refund rate for a cancellation this many days before the meal. */
export const refundRateFor = (
  tiers: readonly RefundTier[],
  daysLeft: number
): number =>
  [...tiers]
    .sort((first, second) => second.minimumDays - first.minimumDays)
    .find((tier) => daysLeft >= tier.minimumDays)?.refundRate ?? 0;
