import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";

import { MealCalendar } from "../components/calendar/MealCalendar";
import { TasksPanel } from "../components/tasks/TasksPanel";

export function DashboardPage() {
  return (
    <WorkspaceTabs
      screen="dashboard"
      panels={{
        tasks: <TasksPanel />,
        calendar: (
          <RemoteDataGate>
            <MealCalendar />
          </RemoteDataGate>
        ),
      }}
    />
  );
}
