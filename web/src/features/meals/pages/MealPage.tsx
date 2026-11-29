import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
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
      showTitle={false}
      header={<MealHeader id={id} roles={roles} />}
      panels={{
        progress: <ProgressStepper id={id} />,
        staffing: <StaffingPanel id={id} />,
        issue: <EquipmentIssueTable id={id} />,
        count: <CountPanel id={id} />,
      }}
    />
  );
}
