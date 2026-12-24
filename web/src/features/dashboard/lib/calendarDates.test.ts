import { describe, expect, it } from "vitest";

import type { CalendarEvent } from "@/models/calendar";

import { DAY_SESSION, nearestEvent, sessionOf } from "./calendarDates";

const event = (date: string, time = "11:00") =>
  ({ date, time }) as CalendarEvent;

describe("sessionOf", () => {
  it.each([
    ["07:30", DAY_SESSION.Morning],
    ["11:59", DAY_SESSION.Morning],
    ["12:00", DAY_SESSION.Afternoon],
    ["18:00", DAY_SESSION.Afternoon],
  ])("puts %s in the %s", (time, session) => {
    expect(sessionOf(event("2027-01-10", time))).toBe(session);
  });
});

describe("nearestEvent", () => {
  const events = [
    event("2027-01-20"),
    event("2026-12-28"),
    event("2027-01-05"),
  ];

  it("looks ahead first", () => {
    expect(nearestEvent(events, new Date(2026, 11, 29))?.date).toBe(
      "2027-01-05"
    );
  });

  it("falls back to the last party when nothing is ahead", () => {
    expect(nearestEvent(events, new Date(2027, 1, 1))?.date).toBe("2027-01-20");
  });

  it("finds nothing without parties", () => {
    expect(nearestEvent([], new Date(2027, 1, 1))).toBeUndefined();
  });
});
