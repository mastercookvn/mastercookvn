"use client";

import { Alert } from "@/components/ui/Alert";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { useToast } from "@/components/ui/Toast";
import { MEAL_STATUS_META } from "@/constants/labels";
import { STAFF_POSITIONS, STAFF_POSITION_LABEL } from "@/constants/staffing";
import {
  CONTRACT_STATUS,
  EQUIPMENT_ISSUE_STATUS,
  MEAL_PROGRESS,
  MEAL_STATUS,
  type MealStatus,
} from "@/constants/statuses";
import { advanceMeal } from "@/lib/backend/actions";
import { plannedStaff } from "@/lib/backend/capacity";
import { dispatch, useSession } from "@/lib/backend/client";
import { formatInstant } from "@/lib/backend/rules";
import { contractOfMeal, issueOf } from "@/lib/backend/selectors";

import { useOperationMeal } from "../../lib/operationMeals";
import { MealStageNotice } from "../MealStageNotice";

const ADVANCE_LABEL: Partial<Record<MealStatus, string>> = {
  [MEAL_STATUS.Confirmed]: "Bắt đầu chuẩn bị",
  [MEAL_STATUS.Preparing]: "Bắt đầu phục vụ",
  [MEAL_STATUS.Serving]: "Kết thúc phục vụ",
};

/** Meal state diagram: one step forward at a time, only while the contract is active. */
export function ProgressStepper({ id }: { id: string }) {
  const showToast = useToast();
  const session = useSession();
  const { state, meal } = useOperationMeal(id);
  if (!meal) return null;
  if (meal.status === MEAL_STATUS.Cancelled) {
    return (
      <MealStageNotice message="Bữa đã hủy. Thủ kho kiểm đếm dụng cụ đã xuất ở tab Kiểm đếm." />
    );
  }

  const contract = contractOfMeal(state, meal);
  const issue = issueOf(state, meal.id);
  const planned = plannedStaff(meal, state.businessSettings.values);
  const assigned = state.staffAssignments.filter(
    (assignment) => assignment.mealId === meal.id
  );
  const stage = MEAL_PROGRESS.indexOf(meal.status);
  const action = ADVANCE_LABEL[meal.status];
  const active = contract?.status === CONTRACT_STATUS.Active;

  return (
    <div className="l-grid l-grid-2 items-start">
      <section className="card l-stack gap-2">
        <h3 className="card-title card-title-flush">Trước khi chuyển bước</h3>
        {STAFF_POSITIONS.filter((position) => planned[position] > 0).map(
          (position) => {
            const count = assigned.filter(
              (assignment) => assignment.position === position
            ).length;
            return (
              <div key={position} className="check-row">
                <span>
                  {STAFF_POSITION_LABEL[position]} {count} / {planned[position]}{" "}
                  người
                </span>
                {count >= planned[position] ? (
                  <Badge tone="good">Đủ</Badge>
                ) : (
                  <Badge tone="wait">Thiếu {planned[position] - count}</Badge>
                )}
              </div>
            );
          }
        )}
        <div className="check-row">
          <span>Phiếu xuất dụng cụ</span>
          {issue?.status === EQUIPMENT_ISSUE_STATUS.Issued ||
          issue?.status === EQUIPMENT_ISSUE_STATUS.Counted ? (
            <Badge tone="good">Đã xuất</Badge>
          ) : (
            <Badge tone="wait">Chưa xuất</Badge>
          )}
        </div>
        {!active ? (
          <Alert tone="wait">
            Hợp đồng chưa có hiệu lực hoặc đã kết thúc nên không chuyển bước
            được.
          </Alert>
        ) : null}
        {action ? (
          <Button
            variant="primary"
            size="lg"
            disabled={!active}
            onClick={() => {
              const outcome = dispatch(
                advanceMeal,
                meal.id,
                session?.name ?? "Nhân viên"
              );
              showToast(
                outcome.ok ? "Đã chuyển bước" : outcome.errors[0],
                outcome.ok ? "success" : "error"
              );
            }}
          >
            {action}
          </Button>
        ) : (
          <p className="text-soft text-small">
            Bước tiếp theo do thủ kho kiểm đếm hoặc kế toán quyết toán.
          </p>
        )}
        <p className="text-small text-soft">
          Không nhảy bước, không lùi trạng thái.
          {meal.status === MEAL_STATUS.Serving &&
          issue?.status !== EQUIPMENT_ISSUE_STATUS.Issued
            ? " Bữa không xuất dụng cụ nên kết thúc sẽ chuyển thẳng sang chờ quyết toán."
            : ""}
        </p>
      </section>
      <section className="card l-stack gap-2">
        <h3 className="card-title card-title-flush">Tiến độ</h3>
        <ol className="l-stack gap-1">
          {MEAL_PROGRESS.map((status, index) => (
            <li key={status} className="check-row">
              <span className={index > stage ? "text-soft" : undefined}>
                {MEAL_STATUS_META[status].label}
              </span>
              {index < stage ? (
                <Badge tone="good">Xong</Badge>
              ) : index === stage ? (
                <Badge tone="info">Hiện tại</Badge>
              ) : null}
            </li>
          ))}
        </ol>
        {meal.statusUpdatedAt ? (
          <p className="text-small text-soft">
            Cập nhật {formatInstant(meal.statusUpdatedAt)}
            {meal.statusUpdatedBy ? ` bởi ${meal.statusUpdatedBy}` : ""}
          </p>
        ) : null}
      </section>
    </div>
  );
}
