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
export type DamageAction = components["schemas"]["EquipmentDamageAction"];

export const DAMAGE_ACTION = {
  Restore: "RESTORE",
  Dispose: "DISPOSE",
} as const satisfies Record<string, DamageAction>;

export const DAMAGE_ACTION_LABEL: Record<DamageAction, string> = {
  [DAMAGE_ACTION.Restore]: "Phục hồi về sẵn sàng",
  [DAMAGE_ACTION.Dispose]: "Loại bỏ khỏi sở hữu",
};

const fetchTypes = () =>
  fetchAllPages((page) => listEquipmentTypes({ page, size: MAX_PAGE_SIZE }));

const fetchStock = () =>
  fetchAllPages((page) => listEquipmentStock({ page, size: MAX_PAGE_SIZE }));

const fetchLowStock = () =>
  fetchAllPages((page) =>
    listEquipmentStock({ belowMinimum: true, page, size: MAX_PAGE_SIZE })
  );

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

/** Equipment types whose ready quantity is below their minimum, for the dashboard alert. */
export const useLowEquipmentStock = () => useApiResource(fetchLowStock);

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
