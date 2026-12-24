import { formatLunarShort, solarToLunar } from "@/lib/lunar";
import type { CalendarEvent } from "@/models/calendar";

export const DAYS_PER_WEEK = 7;

export const WEEKDAYS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"];

export const DAY_SESSION = {
  Morning: "morning",
  Afternoon: "afternoon",
} as const;

export type DaySession = (typeof DAY_SESSION)[keyof typeof DAY_SESSION];

const NOON = "12:00";

/** A party belongs to the half of the day it starts in; evenings count as afternoon. */
export const sessionOf = (event: CalendarEvent): DaySession =>
  event.time < NOON ? DAY_SESSION.Morning : DAY_SESSION.Afternoon;

export const addDays = (date: Date, days: number) =>
  new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);

const mondayIndex = (date: Date) => (date.getDay() + 6) % DAYS_PER_WEEK;

export const startOfWeek = (date: Date) => addDays(date, -mondayIndex(date));

export const isoDate = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;

export const shortDate = (date: Date) =>
  `${String(date.getDate()).padStart(2, "0")}/${String(date.getMonth() + 1).padStart(2, "0")}`;

export const eventsOn = (
  events: CalendarEvent[],
  date: Date
): CalendarEvent[] =>
  events
    .filter((event) => event.date === isoDate(date))
    .sort((first, second) => first.time.localeCompare(second.time));

/** The next party after a week with none, or the last one before it. */
export function nearestEvent(
  events: CalendarEvent[],
  weekStart: Date
): CalendarEvent | undefined {
  const start = isoDate(weekStart);
  const sorted = events.toSorted((first, second) =>
    first.date.localeCompare(second.date)
  );
  return (
    sorted.find((event) => event.date >= start) ??
    sorted.findLast((event) => event.date < start)
  );
}

/** Day 1 shows the month too, as printed Vietnamese calendars do. */
export const lunarLabel = (date: Date) => {
  const lunar = solarToLunar(date);
  return lunar.day === 1 ? formatLunarShort(lunar) : String(lunar.day);
};

export const isLunarMark = (date: Date) => {
  const { day } = solarToLunar(date);
  return day === 1 || day === 15;
};
