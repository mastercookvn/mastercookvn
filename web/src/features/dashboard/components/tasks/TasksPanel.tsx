import { PanelHeader } from "@/components/ui/PanelHeader";
import { EQUIPMENT_STOCK_READER_ROLES } from "@/constants/permissions";
import { hasAnyRole } from "@/constants/roles";
import { getStaffRoles } from "@/lib/auth";

import { StockAlertList } from "./StockAlertList";
import { UpcomingMealList } from "./UpcomingMealList";
import { WorkQueue } from "./WorkQueue";

export async function TasksPanel() {
  const roles = await getStaffRoles();

  return (
    <>
      <PanelHeader title="Việc cần xử lý" />
      <div className="dashboard-home">
        <WorkQueue />
        <div className="l-stack dashboard-side">
          <UpcomingMealList />
          {hasAnyRole(roles, EQUIPMENT_STOCK_READER_ROLES) ? (
            <StockAlertList />
          ) : null}
        </div>
      </div>
    </>
  );
}
