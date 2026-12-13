import { useCallback } from "react";

import { useApiResource } from "@/hooks/useApiResource";
import { listIngredients } from "@/lib/api/catalog";
import { ApiError } from "@/lib/api/error";
import {
  getInventoryPeriod,
  listIngredientPurchases,
  listInventoryLines,
  listInventoryPeriods,
  listPriceProposalBatches,
  listPriceProposalLines,
} from "@/lib/api/inventory";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import type { components } from "@/lib/api/schema";

import { firstDayOf, lastDayOf, previousMonth } from "./inventoryMonth";

export type IngredientView = components["schemas"]["IngredientView"];
export type IngredientPurchaseView =
  components["schemas"]["IngredientPurchaseView"];
export type InventoryPeriodView = components["schemas"]["InventoryPeriodView"];
export type InventoryLineView = components["schemas"]["InventoryLineView"];
export type PriceProposalBatchView =
  components["schemas"]["PriceProposalBatchView"];
export type PriceProposalLineView =
  components["schemas"]["PriceProposalLineView"];
export type RecipeView = components["schemas"]["RecipeView"];

const HTTP_NOT_FOUND = 404;

/** Spring sends null for amounts that are not known yet; the generated types only say optional. */
export const isKnown = (value: number | null | undefined): value is number =>
  value !== null && value !== undefined;

const fetchIngredients = () =>
  fetchAllPages((page) => listIngredients({ page, size: MAX_PAGE_SIZE }));

const fetchActiveIngredients = () =>
  fetchAllPages((page) =>
    listIngredients({ active: true, page, size: MAX_PAGE_SIZE })
  );

const fetchPurchases = (month: string) =>
  fetchAllPages((page) =>
    listIngredientPurchases({
      from: firstDayOf(month),
      to: lastDayOf(month),
      page,
      size: MAX_PAGE_SIZE,
    })
  );

const fetchPurchasesAndIngredients = (month: string) =>
  Promise.all([fetchPurchases(month), fetchActiveIngredients()]).then(
    ([purchases, ingredients]) => ({ purchases, ingredients })
  );

const fetchBatches = () =>
  fetchAllPages((page) =>
    listPriceProposalBatches({ page, size: MAX_PAGE_SIZE })
  );

/** Spring answers 404 until the month's first purchase, count or opening stock creates the period. */
const fetchPeriodOrNull = (month: string) =>
  getInventoryPeriod(month).catch((error: unknown) => {
    if (error instanceof ApiError && error.status === HTTP_NOT_FOUND) {
      return null;
    }
    throw error;
  });

/** First period: no earlier month exists, so its opening stock is typed in once. */
const isFirstPeriod = (month: string) =>
  listInventoryPeriods({ toMonth: previousMonth(month), size: 1 }).then(
    (result) => (result.items ?? []).length === 0
  );

export type PeriodWorkspace = {
  month: string;
  period: InventoryPeriodView | null;
  lines: InventoryLineView[];
  firstPeriod: boolean;
};

const fetchPeriodWorkspace = (month: string): Promise<PeriodWorkspace> =>
  Promise.all([
    fetchPeriodOrNull(month),
    fetchAllPages((page) =>
      listInventoryLines(month, { page, size: MAX_PAGE_SIZE })
    ),
    isFirstPeriod(month),
  ]).then(([period, lines, firstPeriod]) => ({
    month,
    period,
    lines,
    firstPeriod,
  }));

/** UC-DM-03: every ingredient, stopped ones included. */
export const useIngredients = () => useApiResource(fetchIngredients);

/** UC-KHO-01: the month's purchases newest first, with the active ingredients a new line can pick. */
export function useIngredientPurchases(month: string) {
  const load = useCallback(() => fetchPurchasesAndIngredients(month), [month]);
  return useApiResource(load);
}

/** UC-KHO-02/03: one month's period summary and its count lines. */
export function useInventoryPeriod(month: string) {
  const load = useCallback(() => fetchPeriodWorkspace(month), [month]);
  return useApiResource(load);
}

/** UC-KHO-04: batches newest month first. GET never creates the current batch. */
export const usePriceProposalBatches = () => useApiResource(fetchBatches);

export function usePriceProposalLines(batchId: string) {
  const load = useCallback(
    () =>
      fetchAllPages((page) =>
        listPriceProposalLines(batchId, { page, size: MAX_PAGE_SIZE })
      ),
    [batchId]
  );
  return useApiResource(load);
}
