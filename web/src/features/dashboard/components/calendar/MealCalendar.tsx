"use client";

import { useState } from "react";

import { ChevronIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { useToday } from "@/hooks/useToday";
import { formatLunarLong, solarToLunar } from "@/lib/lunar";
import { ROUTES } from "@/constants/routes";
import { MEAL_STATUS } from "@/constants/statuses";
import { formatInstantTime } from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";
import { useDemoState } from "@/lib/demoStore";
import { type CalendarEvent } from "@/models/calendar";

import {
  addDays,
  DAYS_PER_WEEK,
  eventsOn,
  isLunarMark,
  isoDate,
  lunarLabel,
  nearestEvent,
  shortDate,
  startOfWeek,
  WEEKDAYS,
} from "../../lib/calendarDates";
import { CalendarEventChip } from "./CalendarEventChip";
import { LunarDateFinder } from "./LunarDateFinder";
import { WeekCalendar } from "./WeekCalendar";

export const CALENDAR_VIEW = {
  Week: "week",
  Month: "month",
} as const;
export type CalendarView = (typeof CALENDAR_VIEW)[keyof typeof CALENDAR_VIEW];

const LEGEND = [
  { tone: "wait", label: "Chờ khảo sát" },
  { tone: "info", label: "Đã khảo sát" },
  { tone: "good", label: "Đã xác nhận" },
] as const;
const MONTH_CELLS = 42;

/** Every meal the API returned, coloured by how far along it is. */
function useCalendarEvents(): CalendarEvent[] {
  const meals = useDemoState((state) => state.meals);
  const orders = useDemoState((state) => state.orders);
  const contracts = useDemoState((state) => state.contracts);
  /** A meal has an operations page only once its order is under contract. */
  const hrefOf = (meal: Meal) => {
    const order = orders.find((item) => item.id === meal.orderId);
    const contracted = contracts.some((item) => item.orderId === meal.orderId);
    return order && (!contracted || meal.status === MEAL_STATUS.Planned)
      ? ROUTES.workspaceOrder(order.code)
      : ROUTES.workspaceMeal(meal.id);
  };
  return meals
    .filter((meal) => meal.status !== MEAL_STATUS.Cancelled)
    .map((meal) => ({
      id: meal.id,
      date: meal.startsAt.slice(0, 10),
      time: formatInstantTime(meal.startsAt),
      endTime: formatInstantTime(meal.endsAt),
      title: meal.name || meal.eventType,
      tables: meal.servingTables,
      address: meal.address,
      tone:
        meal.status !== MEAL_STATUS.Planned
          ? "good"
          : meal.survey
            ? "info"
            : "wait",
      href: hrefOf(meal),
    }));
}

export function MealCalendar() {
  const today = useToday();
  return today ? <CalendarMonths today={today} /> : null;
}

function CalendarMonths({ today }: { today: Date }) {
  const allEvents = useCalendarEvents();
  const [view, setView] = useState<CalendarView>(CALENDAR_VIEW.Week);
  const [anchor, setAnchor] = useState(today);
  const [showFinder, setShowFinder] = useState(false);

  const weekStart = startOfWeek(anchor);
  const weekDays = Array.from({ length: DAYS_PER_WEEK }, (_, index) =>
    addDays(weekStart, index)
  );
  const monthFirst = new Date(anchor.getFullYear(), anchor.getMonth(), 1);
  const monthGridStart = startOfWeek(monthFirst);
  const monthDays = Array.from({ length: MONTH_CELLS }, (_, index) =>
    addDays(monthGridStart, index)
  );

  const title =
    view === CALENDAR_VIEW.Week
      ? `Tuần ${shortDate(weekDays[0])} – ${shortDate(weekDays[6])}/${weekDays[6].getFullYear()}`
      : `Tháng ${anchor.getMonth() + 1}/${anchor.getFullYear()}`;

  const move = (step: number) =>
    setAnchor(
      view === CALENDAR_VIEW.Week
        ? addDays(anchor, step * DAYS_PER_WEEK)
        : new Date(anchor.getFullYear(), anchor.getMonth() + step, 1)
    );

  const weekEvents = weekDays.flatMap((day) => eventsOn(allEvents, day));
  const nearest = weekEvents.length
    ? undefined
    : nearestEvent(allEvents, weekStart);

  return (
    <section className="l-stack gap-3">
      <div className="calendar-toolbar">
        <div className="l-row gap-2">
          <Button
            size="sm"
            aria-label={
              view === CALENDAR_VIEW.Week ? "Tuần trước" : "Tháng trước"
            }
            onClick={() => move(-1)}
          >
            <ChevronIcon size={16} className="rotate-180" />
          </Button>
          <Button size="sm" onClick={() => setAnchor(today)}>
            Hôm nay
          </Button>
          <Button
            size="sm"
            aria-label={view === CALENDAR_VIEW.Week ? "Tuần sau" : "Tháng sau"}
            onClick={() => move(1)}
          >
            <ChevronIcon size={16} />
          </Button>
          <h2 className="calendar-title" aria-live="polite">
            {title}
          </h2>
          {view === CALENDAR_VIEW.Week && weekEvents.length === 0 ? (
            <span className="text-small text-soft">Chưa có tiệc</span>
          ) : null}
          {view === CALENDAR_VIEW.Week && nearest ? (
            <Button
              size="sm"
              variant="text"
              onClick={() => setAnchor(new Date(`${nearest.date}T00:00`))}
            >
              Đến tiệc gần nhất, {shortDate(new Date(`${nearest.date}T00:00`))}
            </Button>
          ) : null}
        </div>
        <div className="l-row gap-2">
          <Button
            size="sm"
            aria-pressed={showFinder}
            onClick={() => setShowFinder(!showFinder)}
          >
            {showFinder ? "Ẩn tính ngày giỗ" : "Tính ngày giỗ (âm lịch)"}
          </Button>
          <div className="segmented" role="group" aria-label="Chế độ xem lịch">
            <button
              type="button"
              aria-pressed={view === CALENDAR_VIEW.Week}
              onClick={() => setView(CALENDAR_VIEW.Week)}
            >
              Tuần
            </button>
            <button
              type="button"
              aria-pressed={view === CALENDAR_VIEW.Month}
              onClick={() => setView(CALENDAR_VIEW.Month)}
            >
              Tháng
            </button>
          </div>
        </div>
      </div>

      {showFinder ? (
        <LunarDateFinder
          year={anchor.getFullYear()}
          onShow={(date) => {
            setAnchor(date);
            setView(CALENDAR_VIEW.Week);
          }}
        />
      ) : null}

      {view === CALENDAR_VIEW.Week ? (
        <WeekCalendar days={weekDays} events={allEvents} today={today} />
      ) : (
        <div className="calendar-scroll">
          <div className="calendar">
            {WEEKDAYS.map((day) => (
              <div key={day} className="calendar-cell is-head">
                {day}
              </div>
            ))}
            {monthDays.map((day) => {
              const inMonth = day.getMonth() === anchor.getMonth();
              const isToday = isoDate(day) === isoDate(today);
              return (
                <div
                  key={isoDate(day)}
                  className={`calendar-cell ${inMonth ? "" : "is-outside"} ${isToday ? "is-today" : ""}`}
                >
                  <div className="calendar-cell-head">
                    <button
                      type="button"
                      className="calendar-day-link"
                      aria-label={`Xem tuần có ngày ${shortDate(day)}`}
                      onClick={() => {
                        setAnchor(day);
                        setView(CALENDAR_VIEW.Week);
                      }}
                    >
                      {day.getDate()}
                    </button>
                    <small
                      className={
                        isLunarMark(day)
                          ? "calendar-lunar is-mark"
                          : "calendar-lunar"
                      }
                      title={formatLunarLong(solarToLunar(day))}
                    >
                      {lunarLabel(day)}
                    </small>
                  </div>
                  {eventsOn(allEvents, day).map((event) => (
                    <CalendarEventChip
                      key={event.id}
                      time={event.time}
                      title={event.title}
                      tone={event.tone}
                      href={event.href}
                    />
                  ))}
                </div>
              );
            })}
          </div>
        </div>
      )}

      <ul className="calendar-legend" aria-label="Màu trạng thái">
        {LEGEND.map(({ tone, label }) => (
          <li key={tone} className={`tone-${tone}`}>
            <i className="calendar-dot" aria-hidden="true" />
            {label}
          </li>
        ))}
      </ul>
    </section>
  );
}
