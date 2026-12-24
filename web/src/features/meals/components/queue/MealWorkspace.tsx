import { Suspense, type ReactNode } from "react";

import { NoPermissionState } from "@/components/layout/workspace/NoPermissionState";
import { Skeleton } from "@/components/ui/Skeleton";
import { canViewScreen } from "@/constants/permissions";
import { getStaffRoles } from "@/lib/auth";

async function MealWorkspaceContent({ children }: { children: ReactNode }) {
  const roles = await getStaffRoles();
  if (!canViewScreen("meals", roles)) {
    return <NoPermissionState roles={roles} />;
  }

  return children;
}

export function MealWorkspace({ children }: { children: ReactNode }) {
  return (
    <Suspense fallback={<Skeleton className="h-96" />}>
      <MealWorkspaceContent>{children}</MealWorkspaceContent>
    </Suspense>
  );
}
