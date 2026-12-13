"use client";

import { useCallback, useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { num } from "@/components/ui/tableColumns";
import { useToast } from "@/components/ui/Toast";
import { useApiResource } from "@/hooks/useApiResource";
import { getDish, listAffectedDishes, updateDish } from "@/lib/api/catalog";
import { apiErrorMessage } from "@/lib/api/error";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import type { components } from "@/lib/api/schema";
import { formatMoney, formatPercent } from "@/lib/format";

import { isKnown, type RecipeView } from "../../lib/useInventory";

type DishView = components["schemas"]["DishView"];

type AffectedDish = { recipe: RecipeView; dish: DishView };

/** Recipes carry only the dish id, so each affected dish is read for its name and current fields. */
const fetchAffectedDishes = async (
  ingredientId: string
): Promise<AffectedDish[]> => {
  const recipes = await fetchAllPages((page) =>
    listAffectedDishes(ingredientId, { page, size: MAX_PAGE_SIZE })
  );
  const dishes = await Promise.all(
    recipes.map((recipe) => getDish(recipe.dishId ?? ""))
  );
  return recipes.map((recipe, index) => ({ recipe, dish: dishes[index] }));
};

/** UC-KHO-04 step 6: the manager reviews dishes using the ingredient; selling prices change only when chosen here. */
export function AffectedDishesTable({
  ingredientId,
  ingredientName,
}: {
  ingredientId: string;
  ingredientName: string;
}) {
  const load = useCallback(
    () => fetchAffectedDishes(ingredientId),
    [ingredientId]
  );
  const { state, reload } = useApiResource(load);
  const title = `Món dùng ${ingredientName}`;

  return (
    <section className="card l-stack">
      <ApiResourceGate title={title} state={state} onRetry={reload}>
        {(affected) => (
          <AffectedDishes title={title} affected={affected} reload={reload} />
        )}
      </ApiResourceGate>
    </section>
  );
}

function AffectedDishes({
  title,
  affected,
  reload,
}: {
  title: string;
  affected: AffectedDish[];
  reload: () => void;
}) {
  const showToast = useToast();
  const [savingId, setSavingId] = useState<string | null>(null);

  const applySuggestedPrice = async ({ recipe, dish }: AffectedDish) => {
    if (!isKnown(recipe.suggestedPrice)) return;
    setSavingId(dish.id ?? null);
    try {
      await updateDish(dish.id ?? "", {
        categoryId: dish.categoryId ?? "",
        name: dish.name ?? "",
        description: dish.description,
        imageId: dish.imageId,
        standardPrice: recipe.suggestedPrice,
        available: dish.available ?? false,
      });
      showToast(
        `Đã đổi giá bán ${dish.name} cho đơn mới; hợp đồng đã phát hành giữ nguyên`
      );
      reload();
    } catch (error) {
      showToast(apiErrorMessage(error), "error");
    } finally {
      setSavingId(null);
    }
  };

  return (
    <>
      <h3 className="card-title card-title-flush">{title}</h3>
      {affected.length === 0 ? (
        <EmptyState>
          Chưa món nào dùng nguyên liệu này trong định lượng.
        </EmptyState>
      ) : (
        <DataTable
          searchable={false}
          columns={[
            "Món",
            num("Giá bán hiện tại"),
            num("Chi phí ước tính"),
            num("Giá gợi ý"),
            "",
          ]}
          rows={affected.map((item) => {
            const { recipe, dish } = item;
            const target = recipe.targetFoodCost;
            const suggested = recipe.suggestedPrice;
            return [
              dish.name ?? "",
              formatMoney(recipe.currentSellingPrice ?? 0),
              formatMoney(recipe.estimatedCost ?? 0),
              isKnown(suggested)
                ? `${formatMoney(suggested)}${isKnown(target) ? ` (food cost ${formatPercent(target, 0)})` : ""}`
                : "Chưa có",
              <Button
                key="use"
                size="sm"
                disabled={
                  !isKnown(suggested) ||
                  suggested === recipe.currentSellingPrice ||
                  savingId !== null
                }
                onClick={() => void applySuggestedPrice(item)}
              >
                Dùng giá gợi ý
              </Button>,
            ];
          })}
        />
      )}
      <p className="text-small text-soft">
        Giá món chỉ đổi khi quản lý chọn. Hợp đồng đã phát hành không bị ảnh
        hưởng.
      </p>
    </>
  );
}
