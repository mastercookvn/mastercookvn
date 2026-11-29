import { proposedIngredientPrice } from "@/lib/pricing";

export type InventoryPeriodLineInput = {
  name: string;
  unit: string;
  openingQty: number;
  openingValue: number;
  purchasedQty: number;
  purchasedValue: number;
  closingQty: number;
};

/** BR06: weighted average cost of opening stock and purchases. */
export function buildInventoryPeriod(
  month: string,
  inputs: InventoryPeriodLineInput[],
  dishRevenue: number
) {
  const lines = inputs.map((line) => {
    const quantity = line.openingQty + line.purchasedQty;
    const unitCost =
      quantity === 0 ? 0 : (line.openingValue + line.purchasedValue) / quantity;
    const closingValue = Math.round(line.closingQty * unitCost);
    return {
      ...line,
      unitCost,
      closingValue,
      consumed: line.openingValue + line.purchasedValue - closingValue,
      maxQty: line.openingQty + line.purchasedQty,
    };
  });
  const cost = lines.reduce((sum, line) => sum + line.consumed, 0);
  return {
    month,
    lines,
    dishRevenue,
    cost,
    /** Null while there is no dish revenue: food cost is undetermined (BR06). */
    foodCost: dishRevenue > 0 ? cost / dishRevenue : null,
    margin: dishRevenue - cost,
  };
}

export type InventoryPeriod = ReturnType<typeof buildInventoryPeriod>;

// Placeholder until the inventory period API exists.
export const currentInventoryPeriod = (): InventoryPeriod | null => null;

export type PriceProposalInput = {
  name: string;
  unit: string;
  current: number;
  purchases: {
    quantity: number;
    price: number;
    daysBeforeMonthStart: number;
  }[];
  dishes: string;
};

/** BR05: the proposed price follows the period's purchases. */
export const buildPriceProposal = (input: PriceProposalInput) => ({
  ...input,
  proposed: Math.round(
    proposedIngredientPrice(input.purchases) ?? input.current
  ),
});

export type PriceProposal = ReturnType<typeof buildPriceProposal>;

export type AffectedDish = {
  name: string;
  price: number;
  newCost: number;
};

// Placeholder until the price proposal API exists.
export const listPriceProposals = (): PriceProposal[] => [];
export const listAffectedDishes = (): AffectedDish[] => [];
