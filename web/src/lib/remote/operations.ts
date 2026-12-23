"use client";

import type { StaffPosition } from "@/constants/staffing";
import { MEAL_STATUS } from "@/constants/statuses";
import {
  confirmEquipmentIssue,
  saveEquipmentCount,
  saveEquipmentIssueDraft,
} from "@/lib/api/equipment";
import {
  assignStaff,
  recordMealProgress,
  removeStaffAssignment,
  updateStaffAssignment,
} from "@/lib/api/staffing";
import { readDemoState } from "@/lib/demoStore";

import { mutate, once } from "./mutate";

const NEXT_ACTION = {
  [MEAL_STATUS.Confirmed]: "START_PREPARATION",
  [MEAL_STATUS.Preparing]: "START_SERVICE",
  [MEAL_STATUS.Serving]: "FINISH_SERVICE",
} as const;

export const advanceMealProgress = (mealId: string) =>
  mutate(async () => {
    const meal = readDemoState().meals.find((item) => item.id === mealId);
    const action = NEXT_ACTION[meal?.status as keyof typeof NEXT_ACTION];
    if (!action) throw new Error("Bữa này không còn bước để chuyển.");
    await once("progress", [mealId, action], (key) =>
      recordMealProgress(mealId, { action }, key)
    );
  });

/** Saves the draft issue, then confirms it so stock moves. */
export const issueMealEquipment = (
  mealId: string,
  lines: { equipmentName: string; quantity: number }[]
) =>
  mutate(async () => {
    const { equipment } = readDemoState();
    const draft = await saveEquipmentIssueDraft(mealId, {
      lines: lines
        .filter((line) => line.quantity > 0)
        .map((line) => ({
          equipmentTypeId:
            equipment.find((item) => item.name === line.equipmentName)?.id ??
            "",
          quantity: line.quantity,
        })),
    });
    const issueId = draft.id ?? "";
    await once("issue", issueId, (key) => confirmEquipmentIssue(issueId, key));
  });

export const confirmMealCount = (
  mealId: string,
  lines: {
    equipmentName: string;
    good: number;
    damaged: number;
    lost: number;
    customerLiable: number;
  }[],
  reason: string
) =>
  mutate(async () => {
    const issue = readDemoState().issues.find((item) => item.mealId === mealId);
    const issueId = issue?.id;
    if (!issue || !issueId) throw new Error("Bữa này chưa xuất dụng cụ.");
    const body = {
      confirm: true,
      lines: lines.map((line) => ({
        issueLineId:
          issue.lines.find((item) => item.equipmentName === line.equipmentName)
            ?.id ?? "",
        returnedGood: line.good,
        damaged: line.damaged,
        lost: line.lost,
        customerLiableQuantity: line.customerLiable,
        reason: reason.trim() || undefined,
      })),
    };
    await once("count", [issueId, body], (key) =>
      saveEquipmentCount(issueId, key, {
        ...body,
        countedAt: new Date().toISOString(),
      })
    );
  });

/** The API edits one assignment at a time: match the draft against what is saved. */
export const saveMealAssignments = (
  mealId: string,
  rows: {
    staffPhone: string;
    position: StaffPosition;
    task: string;
    startsAt: string;
    endsAt: string;
  }[]
) =>
  mutate(async () => {
    const { staff, staffAssignments } = readDemoState();
    const saved = staffAssignments.filter((item) => item.mealId === mealId);
    const kept = new Set<string>();
    const changes = rows.map((row) => {
      const match = saved.find(
        (item) => item.staffPhone === row.staffPhone && !kept.has(item.id)
      );
      if (match) kept.add(match.id);
      const staffId =
        staff.find((member) => member.phone === row.staffPhone)?.id ?? "";
      const body = {
        staffId,
        position: row.position,
        task: row.task.trim(),
        startsAt: row.startsAt,
        endsAt: row.endsAt,
      };
      return { id: match?.id, body };
    });
    // Removals go first so a freed shift does not collide with its replacement.
    for (const item of saved) {
      if (!kept.has(item.id)) await removeStaffAssignment(item.id);
    }
    for (const { id, body } of changes) {
      if (id) await updateStaffAssignment(id, body);
      else {
        await once("assign", [mealId, body], (key) =>
          assignStaff(mealId, body, key)
        );
      }
    }
  });
