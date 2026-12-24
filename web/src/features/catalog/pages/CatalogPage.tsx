import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";

import { DishesPanel } from "../components/dishes/DishesPanel";
import { ServiceTable } from "../components/services/ServiceTable";
import { MenuSetTable } from "../components/sets/MenuSetTable";

export function CatalogPage() {
  return (
    <WorkspaceTabs
      screen="catalog"
      panels={{
        dishes: (
          <RemoteDataGate>
            <DishesPanel />
          </RemoteDataGate>
        ),
        sets: (
          <RemoteDataGate>
            <MenuSetTable />
          </RemoteDataGate>
        ),
        services: (
          <RemoteDataGate>
            <ServiceTable />
          </RemoteDataGate>
        ),
      }}
    />
  );
}
