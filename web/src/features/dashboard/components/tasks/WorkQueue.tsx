"use client";

import { useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { KpiBar } from "@/components/ui/KpiBar";
import { useApiResource } from "@/hooks/useApiResource";
import { formatInstant } from "@/lib/backend/rules";

import { BLOCKS, loadWork } from "@/features/dashboard/lib/workTasks";

/** The home page shows the most urgent few; the rest are one click away. */
const VISIBLE_TASKS = 5;

export function WorkQueue() {
  const { state, reload } = useApiResource(loadWork);
  const [expanded, setExpanded] = useState(false);

  return (
    <ApiResourceGate title="Việc cần xử lý" state={state} onRetry={reload}>
      {({ blocks, items }) => {
        const tasks = [...items].sort((a, b) =>
          (a.item.dueAt ?? "9").localeCompare(b.item.dueAt ?? "9")
        );
        const hidden = tasks.length - VISIBLE_TASKS;
        return (
          <div className="l-stack gap-2">
            <KpiBar
              items={blocks.map(({ block, count }) => ({
                label: BLOCKS[block].label,
                value: count,
              }))}
            />
            <DataTable
              searchable={false}
              columns={["Việc", "Đối tượng", "Hạn"]}
              rows={(expanded ? tasks : tasks.slice(0, VISIBLE_TASKS)).map(
                ({ block, item }) => [
                  BLOCKS[block].label,
                  <span key="subject" className="text-soft">
                    {item.label ?? item.code}
                  </span>,
                  item.dueAt ? formatInstant(item.dueAt) : "",
                ]
              )}
              rowActions={(expanded
                ? tasks
                : tasks.slice(0, VISIBLE_TASKS)
              ).map(({ block, item }) => ({
                href: BLOCKS[block].href(item),
              }))}
            />
            {hidden > 0 ? (
              <Button
                size="sm"
                className="self-start"
                onClick={() => setExpanded(!expanded)}
              >
                {expanded ? "Thu gọn" : `Xem thêm ${hidden} việc`}
              </Button>
            ) : null}
          </div>
        );
      }}
    </ApiResourceGate>
  );
}
