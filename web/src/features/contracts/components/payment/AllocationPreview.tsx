import { DataTable } from "@/components/ui/DataTable";
import { num } from "@/components/ui/tableColumns";
import { splitByWeight } from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";

import { mealLabel } from "../../lib/contractView";

/** BR01, BR08: money is split over meals by their value. */
export function AllocationPreview({
  meals,
  amount,
}: {
  meals: Meal[];
  amount: number;
}) {
  const shares = splitByWeight(
    amount,
    meals.map((meal) => ({ mealId: meal.id, weight: meal.price.total }))
  );
  return (
    <DataTable
      searchable={false}
      columns={["Bữa", num("Giá trị"), num("Số tiền")]}
      rows={meals.map((meal, index) => [
        mealLabel(meal),
        formatMoney(meal.price.total),
        formatMoney(shares[index].amount),
      ])}
    />
  );
}
