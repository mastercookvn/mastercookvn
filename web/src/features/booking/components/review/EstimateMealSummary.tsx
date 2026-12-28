"use client";

import type { ReactNode } from "react";

import { MENU_MODE, tableSetupLabel } from "@/constants/booking";
import { formatWeekdayDate, parseDayMonthYear } from "@/lib/format";
import { formatLunarLong, solarToLunar } from "@/lib/lunar";
import { useDemoState, type BookingMeal } from "@/lib/demoStore";

import { mealTitle } from "@/features/booking/lib/mealTitle";
import { selectedMenu } from "../../lib/selectedMenu";

export function EstimateMealSummary({
  meal,
  index,
  aside,
}: {
  meal: BookingMeal;
  index: number;
  aside?: ReactNode;
}) {
  const dishes = useDemoState((state) => state.dishes);
  const services = useDemoState((state) => state.services);
  const menuSets = useDemoState((state) => state.menuSets);
  const date = parseDayMonthYear(meal.date);
  const selection = selectedMenu(meal.dishIds, dishes, meal.dishNames);
  const menu =
    meal.mode === MENU_MODE.Set
      ? (menuSets.find((set) => set.id === meal.setId)?.name ?? "Chưa chọn set")
      : `Tự chọn ${selection.length} món: ${selection
          .map((dish) => dish.label)
          .join(", ")}`;
  const chosenServices = meal.services.flatMap((line) => {
    const service = services.find((item) => item.id === line.serviceId);
    return service
      ? [`${service.name} × ${line.quantity} ${service.unit}`]
      : [];
  });

  return (
    <section className="card meal-summary">
      <header className="l-between">
        <div>
          <h3 className="meal-summary-title">
            {mealTitle(meal, `Bữa ${index + 1}`)}
          </h3>
        </div>
        {aside}
      </header>
      <dl className="meal-summary-facts">
        <div>
          <dt>Ngày</dt>
          <dd>
            {date ? formatWeekdayDate(date) : meal.date}
            {date ? (
              <small>Âm lịch: {formatLunarLong(solarToLunar(date))}</small>
            ) : null}
          </dd>
        </div>
        <div>
          <dt>Địa chỉ</dt>
          <dd>{meal.address.trim() || "Chưa nhập"}</dd>
        </div>
        <div>
          <dt>Giờ và số bàn</dt>
          <dd>
            {meal.startTime}–{meal.endTime}, {meal.servingTables} bàn ăn
            <small>{tableSetupLabel(meal.setupTables)}</small>
          </dd>
        </div>
        <div>
          <dt>Loại tiệc</dt>
          <dd>{meal.eventType.trim() || "Chưa nhập"}</dd>
        </div>
        <div>
          <dt>Thực đơn</dt>
          <dd>{menu}</dd>
        </div>
        <div>
          <dt>Dịch vụ</dt>
          <dd>{chosenServices.length ? chosenServices.join(", ") : "Không"}</dd>
        </div>
      </dl>
    </section>
  );
}
