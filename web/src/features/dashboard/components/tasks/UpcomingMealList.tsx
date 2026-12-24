"use client";

import Link from "next/link";

import { Card } from "@/components/ui/Card";
import { CardTitle } from "@/components/ui/CardTitle";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { canViewScreen } from "@/constants/permissions";
import type { Role } from "@/constants/roles";
import { MEAL_STATUS } from "@/constants/statuses";
import { formatInstantDate, formatInstantTime } from "@/lib/backend/rules";

import { mealHref } from "@/features/meals/lib/mealTab";
import { useOperationMeals } from "@/features/meals/lib/operationMeals";

const VISIBLE_MEALS = 6;

export function UpcomingMealList({ roles }: { roles: Role[] }) {
  const canOpen = canViewScreen("meals", roles);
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
        meals.slice(0, VISIBLE_MEALS).map((meal) => {
          const content = (
            <>
              <span>
                <b className="font-normal">
                  {formatInstantDate(meal.startsAt)}
                </b>{" "}
                {formatInstantTime(meal.startsAt)}
                <br />
                <span className="text-soft text-small">
                  {meal.name || meal.eventType}, {meal.servingTables} bàn
                </span>
              </span>
              <StatusBadge domain="meal" status={meal.status} />
            </>
          );
          return canOpen ? (
            <Link
              key={meal.id}
              href={mealHref(meal, roles)}
              className="check-row is-link"
            >
              {content}
            </Link>
          ) : (
            <div key={meal.id} className="check-row">
              {content}
            </div>
          );
        })
      ) : (
        <p className="text-soft text-small">Chưa có tiệc sắp tới.</p>
      )}
      <Link href="?tab=calendar" className="card-link">
        Mở lịch tiệc ({meals.length} tiệc)
      </Link>
    </Card>
  );
}
