import { Suspense } from "react";

import { canViewScreen } from "@/constants/permissions";
import { getStaffRoles } from "@/lib/auth";

import { WorkspaceBreadcrumb } from "./WorkspaceBreadcrumb";
import { WorkspaceMenuButton } from "./WorkspaceMenuButton";
import { WorkspaceSearch } from "./WorkspaceSearch";

/** Orders and contracts are the only records the search finds, so other roles do not see it. */
async function RecordSearch() {
  const roles = await getStaffRoles();
  return canViewScreen("orders", roles) ? <WorkspaceSearch /> : null;
}

export function WorkspaceTopbar() {
  return (
    <header className="workspace-topbar">
      <WorkspaceMenuButton />
      <div className="workspace-breadcrumb">
        <Suspense fallback={null}>
          <WorkspaceBreadcrumb />
        </Suspense>
      </div>
      <Suspense fallback={null}>
        <RecordSearch />
      </Suspense>
    </header>
  );
}
