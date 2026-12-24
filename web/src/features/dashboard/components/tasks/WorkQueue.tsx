"use client";

import { useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { useApiResource } from "@/hooks/useApiResource";
import { formatInstant } from "@/lib/backend/rules";
import { cn } from "@/lib/utils";

import {
  BLOCKS,
  WORK_GROUPS,
  loadWork,
  type WorkGroupId,
} from "@/features/dashboard/lib/workTasks";

/** The home page shows the most urgent ones; the rest are one click away. */
const VISIBLE_TASKS = 12;

export function WorkQueue() {
  const { state, reload } = useApiResource(loadWork);
  const [expanded, setExpanded] = useState(false);
  const [selectedGroup, setSelectedGroup] = useState<WorkGroupId | null>(null);

  return (
    <ApiResourceGate title="Việc cần xử lý" state={state} onRetry={reload}>
      {({ blocks, items }) => {
        const groups = WORK_GROUPS.map((group) => {
          const groupBlocks = blocks.filter(
            ({ block }) => BLOCKS[block].group === group.id
          );
          const total = groupBlocks.reduce((sum, item) => sum + item.count, 0);
          const details = groupBlocks
            .filter(({ count }) => count > 0)
            .map(({ block, count }) => `${count} ${BLOCKS[block].shortLabel}`)
            .join(" · ");
          return {
            ...group,
            visible: groupBlocks.length > 0,
            total,
            details,
          };
        }).filter((group) => group.visible);

        const activeGroup =
          selectedGroup && groups.some((group) => group.id === selectedGroup)
            ? selectedGroup
            : null;

        const filteredTasks = [...items]
          .filter(
            ({ block }) => !activeGroup || BLOCKS[block].group === activeGroup
          )
          .sort((a, b) =>
            (a.item.dueAt ?? "9").localeCompare(b.item.dueAt ?? "9")
          );

        const visibleRows = expanded
          ? filteredTasks
          : filteredTasks.slice(0, VISIBLE_TASKS);
        const hidden = filteredTasks.length - VISIBLE_TASKS;

        return (
          <>
            {groups.length ? (
              <div
                className="work-summary-grid"
                role="group"
                aria-label="Nhóm việc cần xử lý"
              >
                {groups.map((group) => {
                  const isActive = activeGroup === group.id;
                  return (
                    <button
                      key={group.id}
                      type="button"
                      aria-pressed={isActive}
                      className={cn(
                        "work-summary-card",
                        isActive ? "is-active" : null,
                        group.total === 0 ? "is-empty" : null
                      )}
                      onClick={() => {
                        setSelectedGroup(isActive ? null : group.id);
                        setExpanded(false);
                      }}
                    >
                      <b className="work-summary-count">{group.total}</b>
                      <span className="work-summary-text">
                        <span>{group.label}</span>
                        <small>{group.details || "Không có việc tồn"}</small>
                      </span>
                    </button>
                  );
                })}
              </div>
            ) : null}

            <div className="l-stack gap-2">
              <DataTable
                searchable={false}
                emptyText="Không có việc nào đang chờ xử lý."
                columns={["Việc", "Đối tượng", "Hạn"]}
                rows={visibleRows.map(({ block, item }) => [
                  BLOCKS[block].label,
                  <span key="subject" className="text-soft">
                    {item.label ?? item.code}
                  </span>,
                  item.dueAt ? formatInstant(item.dueAt) : "",
                ])}
                rowActions={visibleRows.map(({ block, item }) => ({
                  href: BLOCKS[block].href(item),
                }))}
              />

              <div className="l-row gap-2">
                {hidden > 0 ? (
                  <Button size="sm" onClick={() => setExpanded(!expanded)}>
                    {expanded ? "Thu gọn" : `Xem thêm ${hidden} việc`}
                  </Button>
                ) : null}
                {activeGroup ? (
                  <Button
                    size="sm"
                    variant="text"
                    onClick={() => {
                      setSelectedGroup(null);
                      setExpanded(false);
                    }}
                  >
                    Hiện tất cả việc
                  </Button>
                ) : null}
              </div>
            </div>
          </>
        );
      }}
    </ApiResourceGate>
  );
}
