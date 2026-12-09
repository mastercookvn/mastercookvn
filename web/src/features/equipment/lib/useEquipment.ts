import { useApiResource } from "@/hooks/useApiResource";
import {
  listEquipmentPurchases,
  listEquipmentStock,
  listEquipmentTypes,
} from "@/lib/api/equipment";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import type { components } from "@/lib/api/schema";

export type EquipmentTypeView = components["schemas"]["EquipmentTypeView"];
export type EquipmentStockView = components["schemas"]["EquipmentStockView"];
export type EquipmentPurchaseView =
  components["schemas"]["EquipmentPurchaseView"];

const fetchTypes = () =>
  fetchAllPages((page) => listEquipmentTypes({ page, size: MAX_PAGE_SIZE }));

const fetchStock = () =>
  fetchAllPages((page) => listEquipmentStock({ page, size: MAX_PAGE_SIZE }));

const fetchPurchases = () =>
  fetchAllPages((page) =>
    listEquipmentPurchases({ page, size: MAX_PAGE_SIZE })
  );

const fetchStockAndPurchases = () =>
  Promise.all([fetchStock(), fetchPurchases()]).then(([stock, purchases]) => ({
    stock,
    purchases,
  }));

/** UC-DM-05: every equipment type, stopped ones included. */
export const useEquipmentTypes = () => useApiResource(fetchTypes);

/** UC-KHO-05: current stock snapshot per equipment type. */
export const useEquipmentStock = () => useApiResource(fetchStock);

/** UC-KHO-06: purchases newest first, with the stock the purchase form needs. */
export const useEquipmentPurchases = () =>
  useApiResource(fetchStockAndPurchases);

/** Latest unit price paid per equipment type, suggested on a new purchase line. */
export function lastPurchasePrices(purchases: EquipmentPurchaseView[]) {
  const prices = new Map<string, number>();
  for (const purchase of purchases) {
    for (const line of purchase.lines ?? []) {
      const id = line.equipmentTypeId ?? "";
      if (!prices.has(id)) prices.set(id, line.unitPrice ?? 0);
    }
  }
  return prices;
}

export const shortfall = (item: EquipmentStockView) =>
  Math.max((item.minimumQuantity ?? 0) - (item.readyQuantity ?? 0), 0);
