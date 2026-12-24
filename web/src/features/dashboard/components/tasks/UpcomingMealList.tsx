"use client";

import Link from "next/link";

import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { MEAL_STATUS } from "@/constants/statuses";
import { formatInstantDate, formatInstantTime } from "@/lib/backend/rules";

import { useOperationMeals } from "@/features/meals/lib/operationMeals";

const VISIBLE_MEALS = 8;

export function UpcomingMealList() {
  const meals = useOperationMeals()
    .filter(
      (meal) =>
        meal.status !== MEAL_STATUS.Completed &&
        meal.status !== MEAL_STATUS.Cancelled
    )
    .sort((first, second) => first.startsAt.localeCompare(second.startsAt));

  return (
    <Card>
      <CardTitle>Tiệc sắp tới</CardTitle>
      {meals.length ? (
        meals.slice(0, VISIBLE_MEALS).map((meal) => (
          <div key={meal.id} className="check-row">
            <span>
              <b className="font-medium">{formatInstantDate(meal.startsAt)}</b>{" "}
              {formatInstantTime(meal.startsAt)}
              <br />
              <span className="text-soft text-small">
                {meal.name || meal.eventType}, {meal.servingTables} bàn ăn
              </span>
            </span>
            <StatusBadge domain="meal" status={meal.status} />
          </div>
        ))
      ) : (
        <p className="text-soft text-small">Chưa có tiệc sắp tới.</p>
      )}
      <Link href="?tab=calendar" className="card-link">
        Mở lịch tiệc ({meals.length} tiệc)
      </Link>
    </Card>
  );
}
