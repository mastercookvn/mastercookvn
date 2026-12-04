import { tableSetupLabel } from "@/constants/booking";
import { CalendarIcon, PinIcon } from "@/components/icons";
import { MealPriceBreakdown } from "@/components/ui/MealPriceBreakdown";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { formatInstant, formatInstantTime } from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";

export function MealSummaryCard({
  meal,
  index,
}: {
  meal: Meal;
  index: number;
}) {
  return (
    <section className="card l-stack">
      <div className="l-between">
        <h3 className="card-title card-title-flush">
          Bữa {index + 1}: {meal.name || meal.eventType}
        </h3>
        <StatusBadge domain="meal" status={meal.status} />
      </div>
      <p className="text-small text-soft">
        <CalendarIcon size={16} /> {formatInstant(meal.startsAt)}–
        {formatInstantTime(meal.endsAt)} &nbsp; <PinIcon size={16} />{" "}
        {meal.address}
      </p>
      <p className="text-small">
        {meal.servingTables} bàn ăn,{" "}
        {tableSetupLabel(meal.setupTables).toLowerCase()}
      </p>
      <p className="text-small">
        <b>{meal.menuSetName ?? "Thực đơn"}:</b>{" "}
        {meal.dishes.map((dish) => dish.name).join(", ")}
      </p>
      {meal.services.length ? (
        <p className="text-small">
          <b>Dịch vụ:</b>{" "}
          {meal.services
            .map((line) => `${line.name} × ${line.quantity} ${line.unit}`)
            .join(", ")}
        </p>
      ) : null}
      <div className="max-w-105">
        <MealPriceBreakdown price={meal.price} />
      </div>
    </section>
  );
}
