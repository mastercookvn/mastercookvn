// Business rules from docs/src/specification.md (BR03–BR13), with values from system-parameters.
import { EQUIPMENT_BASIS } from "@/constants/equipment";
import {
  BUSINESS_RULES,
  refundRateFor,
  type BusinessSettings,
} from "@/constants/settings";
import { STAFF_POSITION, type StaffPosition } from "@/constants/staffing";
import { formatPercent, parseDayMonthYear } from "@/lib/format";
import { solarToLunar } from "@/lib/lunar";
import type { EquipmentType } from "@/models/equipment";

import type {
  CountLine,
  Instant,
  MealDish,
  MealPrice,
  MealService,
} from "./types";

const VIETNAM_OFFSET = "+07:00";
const HOUR_MS = 36e5;
const DAY_MS = 864e5;

/** dd/MM/yyyy and HH:mm in Vietnam time to an instant. */
export function toInstant(date: string, time: string): Instant | null {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(date);
  if (!match || !/^([01]\d|2[0-3]):[0-5]\d$/.test(time)) return null;
  const [, day, month, year] = match;
  const instant = `${year}-${month}-${day}T${time}:00${VIETNAM_OFFSET}`;
  if (Number.isNaN(Date.parse(instant))) return null;
  return formatInstantDate(instant) === date ? instant : null;
}

export const instantOf = (date: Date): Instant =>
  new Date(date.getTime() + 7 * HOUR_MS).toISOString().slice(0, 19) +
  VIETNAM_OFFSET;

export const addHours = (instant: Instant, hours: number): Instant =>
  instantOf(new Date(Date.parse(instant) + hours * HOUR_MS));

export const hoursBetween = (from: Instant, to: Instant) =>
  (Date.parse(to) - Date.parse(from)) / HOUR_MS;

/** Whole days from `from` to `to`, counted in 24-hour blocks. */
export const daysBetween = (from: Instant, to: Instant) =>
  Math.floor((Date.parse(to) - Date.parse(from)) / DAY_MS);

export const overlaps = (
  a: { startsAt: Instant; endsAt: Instant },
  b: { startsAt: Instant; endsAt: Instant }
) =>
  Date.parse(a.startsAt) < Date.parse(b.endsAt) &&
  Date.parse(b.startsAt) < Date.parse(a.endsAt);

/** dd/MM/yyyy HH:mm in Vietnam time. */
export function formatInstant(instant: Instant): string {
  const local = new Date(Date.parse(instant) + 7 * HOUR_MS).toISOString();
  return `${local.slice(8, 10)}/${local.slice(5, 7)}/${local.slice(0, 4)} ${local.slice(11, 16)}`;
}

export const formatInstantDate = (instant: Instant) =>
  formatInstant(instant).slice(0, 10);

export const formatInstantTime = (instant: Instant) =>
  formatInstant(instant).slice(11, 16);

/** TS26: nearest rounding unit (500 đồng by default), a half rounds up. */
export const roundMoney = (
  amount: number,
  settings: Pick<BusinessSettings, "moneyRoundingUnit">
) =>
  Math.floor(amount / settings.moneyRoundingUnit + 0.5) *
  settings.moneyRoundingUnit;

/** BR07: max(0, km − TS15) × TS16. */
export const deliveryFeeFor = (
  distanceKm: number | null,
  settings: Pick<BusinessSettings, "freeDeliveryRadiusKm" | "deliveryFeePerKm">
) =>
  distanceKm === null
    ? 0
    : Math.round(
        Math.max(0, distanceKm - settings.freeDeliveryRadiusKm) *
          settings.deliveryFeePerKm
      );

/** BR04: dishes per standard table × tables, plus services, delivery and surcharge, then tax. */
export function calculateMealPrice({
  dishes,
  servingTables,
  services,
  distanceKm,
  surcharge,
  settings,
}: {
  dishes: readonly Pick<MealDish, "unitPrice">[];
  servingTables: number;
  services: readonly Pick<MealService, "unitPrice" | "quantity">[];
  distanceKm: number | null;
  surcharge: number;
  settings: BusinessSettings;
}): MealPrice {
  const dishAmount =
    dishes.reduce((sum, dish) => sum + dish.unitPrice, 0) * servingTables;
  const serviceAmount = services.reduce(
    (sum, line) => sum + line.unitPrice * line.quantity,
    0
  );
  const deliveryFee = deliveryFeeFor(distanceKm, settings);
  const beforeTax = dishAmount + serviceAmount + deliveryFee + surcharge;
  const taxAmount = beforeTax * settings.taxRate;
  const total = roundMoney(beforeTax + taxAmount, settings);
  return {
    dishAmount,
    serviceAmount,
    deliveryFee,
    surcharge,
    taxRate: settings.taxRate,
    taxAmount,
    roundingDifference: total - beforeTax - taxAmount,
    total,
  };
}

/** BR04: fixed holiday lists, solar as dd/MM and lunar as [day, month]; the rate is a sample. */
const SOLAR_HOLIDAYS = ["01/01", "30/04", "01/05", "02/09"];
const LUNAR_HOLIDAYS: [number, number][] = [
  [1, 1],
  [2, 1],
  [3, 1],
  [10, 3],
];
export const HOLIDAY_SURCHARGE_RATE = 0.05;

export function isHoliday(date: string) {
  const solar = parseDayMonthYear(date);
  if (!solar) return false;
  const lunar = solarToLunar(solar);
  return (
    SOLAR_HOLIDAYS.includes(date.slice(0, 5)) ||
    (!lunar.isLeap &&
      LUNAR_HOLIDAYS.some(
        ([day, month]) => lunar.day === day && lunar.month === month
      ))
  );
}

export const holidaySurchargeFor = (date: string, dishAmount: number) =>
  isHoliday(date) ? Math.round(dishAmount * HOLIDAY_SURCHARGE_RATE) : 0;

/** BR03, BR13: per-person items use serving tables × 10; an empty reserve uses TS04. */
export function equipmentDemand(
  item: Pick<EquipmentType, "basis" | "rate" | "reserve">,
  meal: { servingTables: number; setupTables: number },
  settings: Pick<BusinessSettings, "defaultEquipmentReserveRate">,
  manualQuantity = 0
): number {
  if (item.basis === EQUIPMENT_BASIS.Manual || item.rate === null) {
    return manualQuantity;
  }
  const base =
    item.basis === EQUIPMENT_BASIS.Person
      ? meal.servingTables * BUSINESS_RULES.guestsPerStandardTable
      : item.basis === EQUIPMENT_BASIS.SetupTable
        ? meal.setupTables
        : 1;
  const reserve = item.reserve ?? settings.defaultEquipmentReserveRate;
  return Math.ceil(item.rate * base * (1 + reserve) - 1e-9);
}

/** BR12, TS22–TS24. Drivers follow the set-up tables, the stand-in for tables with a tent. */
export function suggestedStaff(
  meal: { servingTables: number; setupTables: number },
  settings: Pick<
    BusinessSettings,
    | "setupTablesPerServer"
    | "minimumCooks"
    | "servingTablesPerCook"
    | "driversPerTenTables"
  >
): Record<StaffPosition, number> {
  return {
    [STAFF_POSITION.Server]: Math.ceil(
      meal.setupTables / settings.setupTablesPerServer
    ),
    [STAFF_POSITION.Cook]: Math.max(
      settings.minimumCooks,
      Math.ceil(meal.servingTables / settings.servingTablesPerCook)
    ),
    [STAFF_POSITION.Driver]:
      Math.ceil(meal.setupTables / 10) * settings.driversPerTenTables,
    [STAFF_POSITION.Counter]: 0,
  };
}

/** BR08: the required deposit of one meal. */
export const requiredDepositFor = (
  mealValue: number,
  settings: Pick<BusinessSettings, "minimumDepositRate" | "moneyRoundingUnit">
) => roundMoney(mealValue * settings.minimumDepositRate, settings);

/** BR08, BR10: refund of one cancelled meal from what was paid for it. */
export function calculateCancellation({
  mealValue,
  paid,
  daysLeft,
  noShow,
  settings,
}: {
  mealValue: number;
  paid: number;
  daysLeft: number;
  noShow: boolean;
  settings: BusinessSettings;
}) {
  const basis = Math.min(mealValue * settings.minimumDepositRate, paid);
  const prepaidExcess = paid - basis;
  const rate = noShow
    ? 0
    : refundRateFor(settings.depositRefundTiers, daysLeft);
  const refund = roundMoney(basis * rate + prepaidExcess, settings);
  return {
    paid,
    basis,
    prepaidExcess,
    rate,
    refund: Math.min(refund, paid),
    retained: paid - Math.min(refund, paid),
  };
}

/** BR13, TS25: within the loss threshold of an item the customer pays nothing. */
export const withinLossThreshold = (
  line: Pick<CountLine, "issued" | "damaged" | "lost">,
  settings: Pick<BusinessSettings, "compensationExemptLossRate">
) =>
  line.damaged + line.lost <= line.issued * settings.compensationExemptLossRate;

export function countLineProblem(
  line: CountLine,
  settings: Pick<BusinessSettings, "compensationExemptLossRate">
): string | null {
  if (line.good + line.damaged + line.lost !== line.issued) {
    return "Tốt + hư + mất phải bằng số xuất";
  }
  if (line.customerLiable > line.damaged + line.lost) {
    return "Số khách chịu vượt số hư và mất";
  }
  if (line.customerLiable > 0 && withinLossThreshold(line, settings)) {
    return `Hư và mất không quá ${formatPercent(settings.compensationExemptLossRate)} số xuất nên được miễn bồi thường`;
  }
  return null;
}

export const countCompensation = (lines: readonly CountLine[]) =>
  lines.reduce(
    (sum, line) => sum + line.customerLiable * line.compensationPrice,
    0
  );

/** BR11: positive means the customer still pays, negative means a refund is due. */
export const settlementBalance = ({
  payable,
  paid,
  refunded,
}: {
  payable: number;
  paid: number;
  refunded: number;
}) => payable - paid + refunded;

/** Splits an amount over meals by weight; the last meal takes the rounding remainder. */
export function splitByWeight(
  amount: number,
  weights: readonly { mealId: string; weight: number }[]
) {
  const total = weights.reduce((sum, item) => sum + item.weight, 0);
  let left = amount;
  return weights.map((item, index) => {
    const share =
      index === weights.length - 1
        ? left
        : total === 0
          ? 0
          : Math.round((amount * item.weight) / total);
    left -= share;
    return { mealId: item.mealId, amount: share };
  });
}
