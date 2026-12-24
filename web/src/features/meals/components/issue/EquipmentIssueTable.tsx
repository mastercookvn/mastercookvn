"use client";

import { CountInput } from "@/components/ui/CountInput";
import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import { num } from "@/components/ui/tableColumns";
import { EQUIPMENT_ISSUE_STATUS, MEAL_STATUS } from "@/constants/statuses";
import { issueMealEquipment } from "@/lib/remote/operations";
import { formatInstantDate, equipmentDemand } from "@/lib/backend/rules";
import { issueOf } from "@/lib/backend/selectors";
import type { Meal } from "@/lib/backend/types";
import type { DemoState } from "@/lib/demoStore";
import { formatNumber } from "@/lib/format";

import { useOperationMeal } from "../../lib/operationMeals";
import { MealStageNotice } from "../MealStageNotice";

/** The quantity the meal's formula asks for; the storekeeper may adjust it. */
const neededFor = (state: DemoState, meal: Meal) =>
  state.equipment.map((item) =>
    equipmentDemand(item, meal, state.businessSettings.values)
  );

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
    <IssueDraft
      key={meal.id}
      state={state}
      meal={meal}
      needed={neededFor(state, meal)}
    />
  );
}

function IssueDraft({
  state,
  meal,
  needed,
}: {
  state: DemoState;
  meal: Meal;
  needed: number[];
}) {
  const showToast = useToast();
  const [quantities, setQuantities] = useState(needed);
  const { equipment } = state;
  const overReady = equipment.map(
    (item, index) => quantities[index] > item.ready
  );
  const emptyIssue = quantities.every((quantity) => quantity <= 0);
  const hasProblem = overReady.some(Boolean);

  return (
    <>
      <DataTable
        label="Phiếu xuất dụng cụ"
        searchPlaceholder="Tìm theo tên dụng cụ"
        hint={`Theo số đã giữ khi nhận đơn: ${meal.servingTables} bàn ăn, ${meal.setupTables} bàn bố trí.`}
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
              rows={equipment.map((item, index) => [
                item.name,
                needed[index],
                item.ready,
                quantities[index],
              ])}
            />
            <Button onClick={() => setQuantities(needed)}>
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
                  equipment.map((item, index) => ({
                    equipmentName: item.name,
                    quantity: quantities[index],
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
        rows={equipment.map((item, index) => [
          item.name,
          formatNumber(needed[index]),
          formatNumber(item.ready),
          <CountInput
            key="issued"
            id={`issue-${index}`}
            className={overReady[index] ? "input-cell has-error" : "input-cell"}
            value={quantities[index]}
            aria-label={`Thực xuất ${item.name}`}
            aria-invalid={overReady[index]}
            onValueChange={(issued) =>
              setQuantities(
                quantities.map((quantity, i) =>
                  i === index ? issued : quantity
                )
              )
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
