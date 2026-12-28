"use client";

import { CountInput } from "@/components/ui/CountInput";
import { useCallback, useState } from "react";

import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import { num } from "@/components/ui/tableColumns";
import { EQUIPMENT_ISSUE_STATUS, MEAL_STATUS } from "@/constants/statuses";
import { useApiResource } from "@/hooks/useApiResource";
import { getMealEquipmentIssuePlan } from "@/lib/api/equipment";
import { issueMealEquipment } from "@/lib/remote/operations";
import { formatInstantDate } from "@/lib/backend/rules";
import { issueOf } from "@/lib/backend/selectors";
import type { EquipmentIssue, Meal } from "@/lib/backend/types";
import type { DemoState } from "@/lib/demoStore";
import { formatNumber } from "@/lib/format";

import { useOperationMeal } from "../../lib/operationMeals";
import { MealStageNotice } from "../MealStageNotice";

/** UC-KHO-06: one issue slip per meal, never more than is ready. */
export function EquipmentIssueTable({ id }: { id: string }) {
  const { state, meal } = useOperationMeal(id);
  if (!meal) return null;
  const issue = issueOf(state, meal.id);
  const issued =
    issue?.status === EQUIPMENT_ISSUE_STATUS.Issued ||
    issue?.status === EQUIPMENT_ISSUE_STATUS.Counted;
  if (!issued && meal.status !== MEAL_STATUS.Preparing) {
    return <MealStageNotice message="Phiếu xuất mở khi bữa đang chuẩn bị." />;
  }
  return issued && issue ? (
    <>
      <div className="l-between">
        <p className="text-soft text-small">
          Đã xuất {issue.lines.length} loại dụng cụ
          {issue.issuedBy ? `, người xuất ${issue.issuedBy}` : ""}.
        </p>
        <StatusBadge domain="equipmentIssue" status={issue.status} />
      </div>
      <DataTable
        columns={["Dụng cụ", num("Thực xuất")]}
        rows={issue.lines.map((line) => [
          line.equipmentName,
          formatNumber(line.quantity),
        ])}
      />
    </>
  ) : (
    <IssuePlan
      key={meal.id}
      equipment={state.equipment}
      meal={meal}
      issue={issue}
    />
  );
}

function IssuePlan({
  equipment,
  meal,
  issue,
}: {
  equipment: DemoState["equipment"];
  meal: Meal;
  issue: EquipmentIssue | null;
}) {
  const load = useCallback(() => getMealEquipmentIssuePlan(meal.id), [meal.id]);
  const { state, reload } = useApiResource(load);
  return (
    <ApiResourceGate title="số dụng cụ đã giữ" state={state} onRetry={reload}>
      {(reserved) =>
        Object.keys(reserved).length ? (
          <IssueDraft
            equipment={equipment}
            meal={meal}
            reserved={reserved}
            issue={issue}
          />
        ) : (
          <MealStageNotice message="Bữa này không có dụng cụ đã giữ để xuất." />
        )
      }
    </ApiResourceGate>
  );
}

function IssueDraft({
  equipment,
  meal,
  reserved,
  issue,
}: {
  equipment: DemoState["equipment"];
  meal: Meal;
  reserved: Record<string, number>;
  issue: EquipmentIssue | null;
}) {
  const showToast = useToast();
  const [quantities, setQuantities] = useState<Record<string, number>>(() => {
    if (issue?.status !== EQUIPMENT_ISSUE_STATUS.Draft) return reserved;
    return Object.fromEntries(
      issue.lines.flatMap((line) =>
        line.equipmentTypeId ? [[line.equipmentTypeId, line.quantity]] : []
      )
    );
  });
  const rows = equipment.map((item) => ({
    ...item,
    needed: reserved[item.id] ?? 0,
    quantity: quantities[item.id] ?? 0,
  }));
  const overReady = rows.map((item) => item.quantity > item.ready);
  const emptyIssue = rows.every((item) => item.quantity <= 0);
  const hasProblem = overReady.some(Boolean);

  return (
    <>
      <DataTable
        label="Phiếu xuất dụng cụ"
        searchPlaceholder="Tìm theo tên dụng cụ"
        hint={`Theo số đã giữ cho bữa: ${meal.servingTables} bàn ăn, ${meal.setupTables} bàn bố trí.`}
        actions={
          <>
            <ExportButton
              title={`Phiếu xuất dụng cụ - bữa ${formatInstantDate(meal.startsAt)}`}
              columns={[
                "Tên dụng cụ",
                "Số lượng cần",
                "Số sẵn sàng",
                "Số thực xuất",
              ]}
              rows={rows.map((item) => [
                item.name,
                item.needed,
                item.ready,
                item.quantity,
              ])}
            />
            <Button onClick={() => setQuantities(reserved)}>
              Đặt lại theo số giữ
            </Button>
            <Button
              variant="primary"
              disabled={hasProblem || emptyIssue}
              title={
                hasProblem
                  ? "Có dòng vượt số sẵn sàng"
                  : emptyIssue
                    ? "Chọn ít nhất một dụng cụ cần xuất"
                    : undefined
              }
              onClick={async () => {
                const outcome = await issueMealEquipment(
                  meal.id,
                  rows.map((item) => ({
                    equipmentTypeId: item.id,
                    quantity: item.quantity,
                  }))
                );
                showToast(
                  outcome.ok
                    ? "Đã xuất. Sẵn sàng giảm, đang sử dụng tăng."
                    : outcome.errors[0],
                  outcome.ok ? "success" : "error"
                );
              }}
            >
              Xác nhận xuất
            </Button>
          </>
        }
        rowProblems={overReady}
        columns={["Dụng cụ", num("Cần"), num("Sẵn sàng"), num("Thực xuất")]}
        rows={rows.map((item, index) => [
          item.name,
          formatNumber(item.needed),
          formatNumber(item.ready),
          <CountInput
            key="issued"
            id={`issue-${item.id}`}
            className={overReady[index] ? "input-cell has-error" : "input-cell"}
            value={item.quantity}
            aria-label={`Thực xuất ${item.name}`}
            aria-invalid={overReady[index]}
            onValueChange={(issued) =>
              setQuantities((previous) => ({ ...previous, [item.id]: issued }))
            }
          />,
        ])}
      />
      {hasProblem ? (
        <p className="field-error">Số thực xuất không được vượt số sẵn sàng.</p>
      ) : null}
    </>
  );
}
