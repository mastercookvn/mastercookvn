import { RemoteDataGate } from "@/components/ui/RemoteDataGate";
import { getStaffRoles } from "@/lib/auth";

import { MealListPanel } from "../components/queue/MealListPanel";

export async function MealListPage() {
  const roles = await getStaffRoles();
  return (
    <RemoteDataGate>
      <MealListPanel roles={roles} />
    </RemoteDataGate>
  );
}
