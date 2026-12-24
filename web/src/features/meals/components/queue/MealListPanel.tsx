"use client";

import { useState } from "react";

import { DataTable } from "@/components/ui/DataTable";
import { FilterSelect } from "@/components/ui/FilterSelect";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { num } from "@/components/ui/tableColumns";
import { MEAL_STATUS_META } from "@/constants/labels";
import type { Role } from "@/constants/roles";
import {
  MEAL_PROGRESS,
  MEAL_STATUS,
  type MealStatus,
} from "@/constants/statuses";
import { formatInstantDate, formatInstantTime } from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";

import { mealHref } from "../../lib/mealTab";
import { useOperationMeals } from "../../lib/operationMeals";

const MEAL_FILTER = { Open: "OPEN", All: "ALL" } as const;

type MealFilter = (typeof MEAL_FILTER)[keyof typeof MEAL_FILTER] | MealStatus;

const NEXT_STEP: Record<MealStatus, string> = {
  [MEAL_STATUS.Planned]: "",
  [MEAL_STATUS.Confirmed]: "Phân công, bắt đầu chuẩn bị",
  [MEAL_STATUS.Preparing]: "Xuất dụng cụ, bắt đầu phục vụ",
  [MEAL_STATUS.Serving]: "Kết thúc phục vụ",
  [MEAL_STATUS.AwaitingCount]: "Kiểm đếm dụng cụ",
  [MEAL_STATUS.AwaitingSettlement]: "Kế toán quyết toán",
  [MEAL_STATUS.Completed]: "",
  [MEAL_STATUS.Cancelled]: "Kiểm đếm dụng cụ đã xuất",
};

const keeps = (filter: MealFilter, meal: Meal) =>
  filter === MEAL_FILTER.All ||
  (filter === MEAL_FILTER.Open
    ? meal.status !== MEAL_STATUS.Completed
    : meal.status === filter);

/** Meals under contract by date; a row opens the tab its stage and the viewer's role need. */
export function MealListPanel({ roles }: { roles: Role[] }) {
  const meals = useOperationMeals();
  const [filter, setFilter] = useState<MealFilter>(MEAL_FILTER.Open);

  const options: { value: MealFilter; label: string }[] = [
    { value: MEAL_FILTER.Open, label: "Cần vận hành" },
    ...[...MEAL_PROGRESS, MEAL_STATUS.Cancelled].map((status) => ({
      value: status,
      label: MEAL_STATUS_META[status].label,
    })),
    { value: MEAL_FILTER.All, label: "Tất cả bữa" },
  ];
  const visible = meals.filter((meal) => keeps(filter, meal));

  return (
    <DataTable
      resetKey={filter}
      label="Danh sách bữa cần vận hành"
      alwaysShowSearch
      searchPlaceholder="Tìm theo tên bữa, địa chỉ"
      emptyText="Không có bữa nào ở trạng thái này."
      filters={
        <FilterSelect
          label="Lọc theo trạng thái bữa"
          options={options.map((option) => ({
            ...option,
            count: meals.filter((meal) => keeps(option.value, meal)).length,
          }))}
          value={filter}
          onChange={setFilter}
        />
      }
      columns={[
        "Ngày tiệc",
        "Giờ",
        "Bữa tiệc",
        num("Bàn ăn"),
        "Trạng thái",
        "Việc tiếp theo",
      ]}
      rowActions={visible.map((meal) => ({ href: mealHref(meal, roles) }))}
      rows={visible.map((meal) => [
        formatInstantDate(meal.startsAt),
        <span key="time" className="whitespace-nowrap">
          {formatInstantTime(meal.startsAt)}–{formatInstantTime(meal.endsAt)}
        </span>,
        <span key="name" className="cell-stack">
          <span>{meal.name || meal.eventType}</span>
          <small>{meal.address}</small>
        </span>,
        meal.servingTables,
        <StatusBadge key="status" domain="meal" status={meal.status} />,
        NEXT_STEP[meal.status],
      ])}
    />
  );
}
