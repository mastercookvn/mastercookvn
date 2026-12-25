import {
  getBookingStatistics,
  getFoodCostReport,
  getRevenueReport,
} from "@/lib/api/reporting";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";

export type MonthlyRevenue = {
  /** mm/yyyy */
  month: string;
  dishRevenue: number;
  /** Null until the month's inventory is closed. */
  foodCost: number | null;
  consumptionCost: number | null;
  margin: number | null;
};

export type RevenueReport = {
  period: string;
  months: MonthlyRevenue[];
  dishRevenue: number;
  foodCost: number | null;
  margin: number | null;
  averageRating: number | null;
  cashFlow: {
    received: number;
    refunded: number;
    retained: number;
    compensation: number;
  };
  orderStats: {
    completed: number;
    inProgress: number;
    cancelled: number;
  };
};

export type ReportRange = {
  /** yyyy-MM, both months included. */
  fromMonth: string;
  toMonth: string;
};

const monthLabel = (month: string) =>
  `${month.slice(5, 7)}/${month.slice(0, 4)}`;

const SELECTABLE_MONTHS = 36;

/** Months a report can start or end in, newest first. */
export const monthOptions = (now: Date) =>
  Array.from({ length: SELECTABLE_MONTHS }, (_, index) => {
    const date = new Date(now.getFullYear(), now.getMonth() - index, 1);
    const value = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;
    return { value, label: monthLabel(value) };
  });

/** "01/2026" as "1/26", so a year of months fits under a chart. */
export const shortMonth = (month: string) =>
  `${Number(month.slice(0, 2))}/${month.slice(-2)}`;

const lastDayOf = (month: string) => {
  const [year, number] = month.split("-").map(Number);
  return `${month}-${String(new Date(year, number, 0).getDate()).padStart(2, "0")}`;
};

const sum = (values: number[]) =>
  values.reduce((total, item) => total + item, 0);

export async function loadRevenueReport({
  fromMonth,
  toMonth,
}: ReportRange): Promise<RevenueReport> {
  const from = `${fromMonth}-01`;
  const to = lastDayOf(toMonth);
  const [revenue, costs, bookings] = await Promise.all([
    getRevenueReport({
      from,
      to,
      groupBy: "MONTH",
      size: MAX_PAGE_SIZE,
    }),
    fetchAllPages((page) =>
      getFoodCostReport({ fromMonth, toMonth, page, size: MAX_PAGE_SIZE })
    ),
    getBookingStatistics({ from, to }),
  ]);
  const closed = costs.filter((row) => row.actualFoodCost !== undefined);
  const costOf = new Map(
    closed.map((row) => [(row.month ?? "").slice(0, 7), row])
  );
  const months = (revenue.rows?.items ?? []).map((row) => {
    const month = (row.periodStartsOn ?? "").slice(0, 7);
    const cost = costOf.get(month);
    return {
      month: monthLabel(month),
      dishRevenue: row.totals?.dishRevenue ?? 0,
      foodCost: cost?.actualFoodCost ?? null,
      consumptionCost: cost?.consumptionCost ?? null,
      margin: cost?.ingredientProfit ?? null,
    };
  });
  const closedRevenue = sum(closed.map((row) => row.dishRevenue ?? 0));
  const consumption = sum(closed.map((row) => row.consumptionCost ?? 0));
  const meals = bookings.mealsByStatus ?? {};
  const completed = meals.COMPLETED ?? 0;
  const cancelled = bookings.cancelledMealCount ?? 0;
  return {
    period:
      fromMonth === toMonth
        ? monthLabel(fromMonth)
        : `${monthLabel(fromMonth)} – ${monthLabel(toMonth)}`,
    months,
    dishRevenue: revenue.totals?.dishRevenue ?? 0,
    // Food cost covers closed months only.
    foodCost: closedRevenue ? consumption / closedRevenue : null,
    margin: closed.length
      ? sum(closed.map((row) => row.ingredientProfit ?? 0))
      : null,
    averageRating: bookings.averageRating ?? null,
    cashFlow: {
      received: revenue.totals?.payments ?? 0,
      refunded: revenue.totals?.refunds ?? 0,
      retained: revenue.totals?.retainedCancellationMoney ?? 0,
      compensation: revenue.totals?.compensation ?? 0,
    },
    orderStats: {
      completed,
      inProgress: Math.max(
        (bookings.mealCount ?? 0) - completed - cancelled,
        0
      ),
      cancelled,
    },
  };
}
