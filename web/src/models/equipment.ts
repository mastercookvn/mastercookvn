import type { EquipmentBasis } from "@/constants/equipment";

export type EquipmentType = {
  id: string;
  name: string;
  /** Data URL of an uploaded photo. */
  image?: string;
  unit: string;
  basis: EquipmentBasis;
  rate: number | null;
  reserve: number | null;
  minimum: number;
  compensation: number;
  /** Last purchase price, suggested on a new purchase line. */
  purchasePrice: number;
  owned: number;
  ready: number;
  inUse: number;
  damaged: number;
};

export type EquipmentPurchaseLine = {
  equipment: string;
  quantity: number;
  price: number;
};

export type EquipmentPurchase = {
  code: string;
  date: string;
  supplier: string;
  phone: string;
  lines: EquipmentPurchaseLine[];
  /** Data URLs of receipt photos. */
  photos: string[];
};

export const equipmentPurchaseTotal = (lines: EquipmentPurchaseLine[]) =>
  lines.reduce((sum, line) => sum + line.quantity * line.price, 0);
