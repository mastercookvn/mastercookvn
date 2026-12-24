import { EQUIPMENT_STOCK_READER_ROLES } from "@/constants/permissions";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";
import { hasAnyRole } from "@/constants/roles";
import { getStaffRoles } from "@/lib/auth";

import { StockAlertList } from "./StockAlertList";
import { UpcomingMealList } from "./UpcomingMealList";
import { WorkQueue } from "./WorkQueue";

export async function TasksPanel() {
  const roles = await getStaffRoles();

  return (
    <div className="dashboard-home">
      <WorkQueue />
      <div className="l-stack dashboard-side">
        <RemoteDataGate>
          <UpcomingMealList roles={roles} />
        </RemoteDataGate>
        {hasAnyRole(roles, EQUIPMENT_STOCK_READER_ROLES) ? (
          <StockAlertList />
        ) : null}
      </div>
    </div>
  );
}
