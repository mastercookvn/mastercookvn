"use client";

import { PageHeader } from "@/components/layout/workspace/PageHeader";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBadge } from "@/components/ui/StatusBadge";
import type { Role } from "@/constants/roles";
import { formatInstantDate, formatInstantTime } from "@/lib/backend/rules";
import { useDemoLoaded } from "@/lib/demoStore";

import { useOperationMeal } from "../lib/operationMeals";

import { MealSwitcher } from "./queue/MealSwitcher";

export function MealHeader({ id, roles }: { id: string; roles: Role[] }) {
  const loaded = useDemoLoaded();
  const { meal } = useOperationMeal(id);

  if (!meal) {
    return loaded ? (
      <EmptyState>Không tìm thấy bữa này trong danh sách vận hành.</EmptyState>
    ) : null;
  }

  return (
    <PageHeader
      screen="meals"
      meta={
        <>
          <StatusBadge domain="meal" status={meal.status} />
          <span>
            {meal.name || meal.eventType} · {formatInstantDate(meal.startsAt)} ·{" "}
            {formatInstantTime(meal.startsAt)}–{formatInstantTime(meal.endsAt)}{" "}
            · {meal.servingTables} bàn
          </span>
          <span>{meal.address}</span>
        </>
      }
      aside={<MealSwitcher currentId={meal.id} roles={roles} />}
    />
  );
}
