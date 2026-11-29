import { Suspense } from "react";

import { Alert } from "@/components/ui/Alert";
import { Tabs } from "@/components/ui/Tabs";

import { DishGrid } from "@/features/menu/components/dishes/DishGrid";
import { MenuSetGrid } from "@/features/menu/components/sets/MenuSetGrid";

const ITEMS = [
  { value: "dishes", label: "Món ăn" },
  { value: "sets", label: "Set thực đơn" },
];

export function MenuTabs() {
  return (
    <Tabs
      items={ITEMS}
      panelClassName="tab-panel page-stack"
      panels={{
        dishes: (
          <>
            <Suspense fallback={null}>
              <DishGrid />
            </Suspense>
            <Alert tone="info">
              Muốn tự chọn món? Chọn ít nhất 6 món khi đặt tiệc.
            </Alert>
          </>
        ),
        sets: <MenuSetGrid />,
      }}
    />
  );
}
