import Link from "next/link";

import { formatLunarLong, solarToLunar } from "@/lib/lunar";
import { cn } from "@/lib/utils";
import type { CalendarEvent } from "@/models/calendar";

import {
  DAY_SESSION,
  eventsOn,
  isLunarMark,
  isoDate,
  lunarLabel,
  sessionOf,
  shortDate,
  WEEKDAYS,
} from "../../lib/calendarDates";

const SESSIONS = [
  { value: DAY_SESSION.Morning, label: "Sáng", hint: "Trước 12:00" },
  { value: DAY_SESSION.Afternoon, label: "Chiều", hint: "Từ 12:00" },
];

/** The month grid's look for one week, with morning and afternoon parties in their own rows. */
export function WeekCalendar({
  days,
  events,
  today,
}: {
  days: Date[];
  events: CalendarEvent[];
  today: Date;
}) {
  const columns = days.map((day) => ({
    day,
    isToday: isoDate(day) === isoDate(today),
    events: eventsOn(events, day),
  }));

  return (
    <div className="calendar-scroll">
      <table className="calendar-week">
        <thead>
          <tr>
            <td />
            {columns.map(({ day, isToday }, index) => (
              <th
                key={isoDate(day)}
                scope="col"
                className={isToday ? "is-today" : undefined}
                aria-current={isToday ? "date" : undefined}
              >
                <span>{WEEKDAYS[index]}</span>
                <b>{shortDate(day)}</b>
                <small
                  className={cn(
                    "calendar-lunar",
                    isLunarMark(day) && "is-mark"
                  )}
                  title={formatLunarLong(solarToLunar(day))}
                >
                  {lunarLabel(day)}
                </small>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {SESSIONS.map(({ value, label, hint }) => (
            <tr key={value}>
              <th scope="row">
                <b>{label}</b>
                <small>{hint}</small>
              </th>
              {columns.map(({ day, isToday, events: dayEvents }) => (
                <td
                  key={isoDate(day)}
                  className={isToday ? "is-today" : undefined}
                >
                  {dayEvents
                    .filter((event) => sessionOf(event) === value)
                    .map((event) => (
                      <Link
                        key={event.id}
                        href={event.href}
                        className={`calendar-week-event tone-${event.tone}`}
                        title={event.address}
                      >
                        <span className="calendar-event-time">
                          {event.time}–{event.endTime}
                        </span>
                        <b>{event.title}</b>
                        <small>{event.tables} bàn</small>
                        <small className="calendar-week-address">
                          {event.address}
                        </small>
                      </Link>
                    ))}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
