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
    ) : (
      <PageHeader title="Đang tải bữa tiệc…" />
    );
  }

  return (
    <PageHeader
      title={meal.name || meal.eventType}
      status={<StatusBadge domain="meal" status={meal.status} />}
      meta={
        <>
          <span>
            {formatInstantDate(meal.startsAt)},{" "}
            {formatInstantTime(meal.startsAt)}–{formatInstantTime(meal.endsAt)}
          </span>
          <span>{meal.servingTables} bàn ăn</span>
          <span>{meal.address}</span>
        </>
      }
      aside={<MealSwitcher currentId={meal.id} roles={roles} />}
    />
  );
}
