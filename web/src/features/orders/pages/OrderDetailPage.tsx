import type { ReactNode } from "react";

import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";

import { AcceptanceRail } from "../components/acceptance/AcceptanceRail";
import { CapacityCheck } from "../components/capacity/CapacityCheck";
import { OrderHeader } from "../components/detail/OrderHeader";
import { OrderMealsPanel } from "../components/detail/OrderMealsPanel";
import { SiteSurveyForm } from "../components/survey/SiteSurveyForm";

export function OrderDetailPage({ code }: { code: string }) {
  const withRail = (panel: ReactNode) => (
    <RemoteDataGate>
      <div className="l-grid l-grid-decision">
        <div className="l-stack">{panel}</div>
        <AcceptanceRail code={code} />
      </div>
    </RemoteDataGate>
  );

  return (
    <WorkspaceTabs
      screen="orderDetail"
      header={<OrderHeader code={code} />}
      panels={{
        meals: withRail(<OrderMealsPanel code={code} />),
        survey: withRail(<SiteSurveyForm code={code} />),
        capacity: withRail(<CapacityCheck code={code} />),
      }}
    />
  );
}
