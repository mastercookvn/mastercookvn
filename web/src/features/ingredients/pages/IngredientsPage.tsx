import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { getStaffRoles } from "@/lib/auth";

import { IngredientTable } from "../components/catalog/IngredientTable";
import { ClosingPanel } from "../components/closing/ClosingPanel";
import { PricingPanel } from "../components/pricing/PricingPanel";
import { PurchasesPanel } from "../components/purchases/PurchasesPanel";
import { StocktakeTable } from "../components/stocktake/StocktakeTable";

export async function IngredientsPage() {
  const roles = await getStaffRoles();

  return (
    <WorkspaceTabs
      screen="ingredients"
      panels={{
        purchases: <PurchasesPanel />,
        stocktake: <StocktakeTable />,
        closing: <ClosingPanel roles={roles} />,
        pricing: <PricingPanel />,
        catalog: <IngredientTable />,
      }}
    />
  );
}
