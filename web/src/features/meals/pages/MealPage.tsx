import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";
import { getStaffRoles } from "@/lib/auth";

import { CountPanel } from "../components/count/CountPanel";
import { EquipmentIssueTable } from "../components/issue/EquipmentIssueTable";
import { MealHeader } from "../components/MealHeader";
import { ProgressStepper } from "../components/progress/ProgressStepper";
import { StaffingPanel } from "../components/staffing/StaffingPanel";

export async function MealPage({ id }: { id: string }) {
  const roles = await getStaffRoles();

  return (
    <WorkspaceTabs
      screen="meals"
      header={<MealHeader id={id} roles={roles} />}
      panels={{
        progress: (
          <RemoteDataGate>
            <ProgressStepper id={id} roles={roles} />
          </RemoteDataGate>
        ),
        staffing: (
          <RemoteDataGate>
            <StaffingPanel id={id} />
          </RemoteDataGate>
        ),
        issue: (
          <RemoteDataGate>
            <EquipmentIssueTable id={id} />
          </RemoteDataGate>
        ),
        count: (
          <RemoteDataGate>
            <CountPanel id={id} />
          </RemoteDataGate>
        ),
      }}
    />
  );
}
