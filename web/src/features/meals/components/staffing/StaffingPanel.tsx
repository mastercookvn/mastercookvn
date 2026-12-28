"use client";

import { useState } from "react";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { CloseIcon, PlusIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { PanelToolbar } from "@/components/ui/PanelToolbar";
import { Select } from "@/components/ui/Select";
import { TimeSelect } from "@/components/ui/TimeSelect";
import { useToast } from "@/components/ui/Toast";
import type { BusinessSettings } from "@/constants/settings";
import {
  STAFF_POSITION,
  STAFF_POSITIONS,
  STAFF_POSITION_LABEL,
  type StaffPosition,
} from "@/constants/staffing";
import { MEAL_STATUS } from "@/constants/statuses";
import {
  assignmentErrors,
  type AssignmentInput,
} from "@/lib/backend/assignments";
import { saveMealAssignments } from "@/lib/remote/operations";
import { plannedStaff, staffWindow } from "@/lib/backend/capacity";
import {
  addHours,
  formatInstantDate,
  formatInstantTime,
  toInstant,
} from "@/lib/backend/rules";
import type { Meal } from "@/lib/backend/types";
import type { DemoState } from "@/lib/demoStore";

import { useOperationMeal } from "../../lib/operationMeals";
import { MealStageNotice } from "../MealStageNotice";

export type DraftRow = {
  staffPhone: string;
  position: StaffPosition;
  task: string;
  from: string;
  to: string;
};

export const toAssignmentInputs = (
  meal: Pick<Meal, "startsAt" | "endsAt">,
  rows: DraftRow[],
  settings: Pick<BusinessSettings, "staffArrivalBeforeHours">
): AssignmentInput[] => {
  const startDate = formatInstantDate(staffWindow(meal, settings).startsAt);
  return rows.map((row) => {
    const startsAt = toInstant(startDate, row.from) ?? meal.startsAt;
    const sameDayEnd = toInstant(startDate, row.to) ?? meal.endsAt;
    const endsAt =
      Date.parse(sameDayEnd) <= Date.parse(startsAt)
        ? addHours(sameDayEnd, 24)
        : sameDayEnd;
    return {
      staffPhone: row.staffPhone,
      position: row.position,
      task: row.task,
      startsAt,
      endsAt,
    };
  });
};

/** UC-NS-02: one free, active person of the matching position per planned seat. */
function propose(state: DemoState, meal: Meal): DraftRow[] {
  const settings = state.businessSettings.values;
  const planned = plannedStaff(meal, settings);
  const window = staffWindow(meal, settings);
  const from = formatInstantTime(window.startsAt);
  const to = formatInstantTime(window.endsAt);
  const rows: DraftRow[] = [];
  for (const position of STAFF_POSITIONS) {
    const candidates = state.staff.filter(
      (member) => member.active && member.position === position
    );
    for (let seat = 0; seat < planned[position]; seat += 1) {
      const free = candidates.find(
        (member) =>
          !rows.some((row) => row.staffPhone === member.phone) &&
          assignmentErrors(
            state,
            meal.id,
            toAssignmentInputs(
              meal,
              [
                ...rows,
                { staffPhone: member.phone, position, task: "", from, to },
              ],
              settings
            )
          ).length === 0
      );
      rows.push({
        staffPhone: free?.phone ?? "",
        position,
        task: "",
        from,
        to,
      });
    }
  }
  return rows;
}

export function StaffingPanel({ id }: { id: string }) {
  const { state, meal } = useOperationMeal(id);
  if (!meal) return null;
  const saved: DraftRow[] = state.staffAssignments
    .filter((assignment) => assignment.mealId === meal.id)
    .map((assignment) => ({
      staffPhone: assignment.staffPhone,
      position: assignment.position,
      task: assignment.task,
      from: formatInstantTime(assignment.startsAt),
      to: formatInstantTime(assignment.endsAt),
    }));
  if (meal.status !== MEAL_STATUS.Confirmed) {
    return (
      <>
        <MealStageNotice message="Chỉ phân công khi bữa đã xác nhận và chưa bắt đầu chuẩn bị." />
        {meal.status === MEAL_STATUS.Preparing && saved.length ? (
          <DataTable
            label="Phân công đã lưu"
            columns={["Vị trí", "Nhân viên", "Nhiệm vụ", "Từ", "Đến"]}
            rows={saved.map((row) => [
              STAFF_POSITION_LABEL[row.position],
              state.staff.find((member) => member.phone === row.staffPhone)
                ?.name ?? row.staffPhone,
              row.task,
              row.from,
              row.to,
            ])}
          />
        ) : null}
      </>
    );
  }

  return (
    <StaffingEditor
      key={JSON.stringify(saved)}
      state={state}
      meal={meal}
      saved={saved}
    />
  );
}

function StaffingEditor({
  state,
  meal,
  saved,
}: {
  state: DemoState;
  meal: Meal;
  saved: DraftRow[];
}) {
  const showToast = useToast();
  const [draft, setDraft] = useState<DraftRow[]>(() =>
    saved.length ? saved : propose(state, meal)
  );
  const [submitted, setSubmitted] = useState(false);

  const settings = state.businessSettings.values;
  const planned = plannedStaff(meal, settings);
  const errors = assignmentErrors(
    state,
    meal.id,
    toAssignmentInputs(meal, draft, settings)
  );
  const dirty = JSON.stringify(draft) !== JSON.stringify(saved);
  const isProposal = saved.length === 0;

  const update = (index: number, patch: Partial<DraftRow>) =>
    setDraft(draft.map((row, i) => (i === index ? { ...row, ...patch } : row)));

  const save = async () => {
    setSubmitted(true);
    if (errors.length) return;
    const outcome = await saveMealAssignments(
      meal.id,
      toAssignmentInputs(meal, draft, settings)
    );
    showToast(
      outcome.ok
        ? `Đã lưu ${draft.length} phân công. Báo nhân viên qua Zalo hoặc điện thoại.`
        : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
  };

  const planPages = usePagination(draft, PAGE_SIZE.EntryLines);

  return (
    <>
      <PanelToolbar
        actions={
          <Button
            onClick={() => {
              setDraft(propose(state, meal));
              setSubmitted(false);
              showToast("Đã đề xuất lại theo quy mô bữa", "info");
            }}
          >
            Đề xuất lại
          </Button>
        }
      >
        <p className="panel-toolbar-hint">
          {meal.setupTables} bàn bố trí, {meal.servingTables} bàn ăn. Có mặt
          trước giờ tiệc ít nhất {settings.staffArrivalBeforeHours} giờ, tối đa{" "}
          {settings.maximumWorkingHoursPerDay} giờ một ngày, nghỉ ít nhất{" "}
          {settings.minimumRestHoursBetweenShifts} giờ giữa hai ca.
        </p>
      </PanelToolbar>

      <ul className="staffing-demand">
        {STAFF_POSITIONS.map((position) => {
          const filled = draft.filter(
            (row) => row.position === position && row.staffPhone
          ).length;
          const needed = planned[position];
          return (
            <li key={position}>
              <span>{STAFF_POSITION_LABEL[position]}</span>
              <b>
                {filled}
                <small> / {needed}</small>
              </b>
              {filled < needed ? (
                <Badge tone="wait">Thiếu {needed - filled}</Badge>
              ) : (
                <Badge tone="good">Đủ</Badge>
              )}
            </li>
          );
        })}
      </ul>
      {isProposal ? (
        <Alert tone="info">
          Đây là bản đề xuất, chưa lưu. Đổi người, giờ hoặc nhiệm vụ nếu cần rồi
          bấm Lưu phân công.
        </Alert>
      ) : null}

      <div className="staffing-plan">
        <div className="staffing-plan-head" aria-hidden="true">
          <span>Vị trí</span>
          <span>Nhân viên</span>
          <span>Nhiệm vụ</span>
          <span>Từ</span>
          <span>Đến</span>
          <span />
        </div>
        <ol>
          {planPages.pageItems.map((row, position) => {
            const index = planPages.offset + position;
            const profile = state.staff.find(
              (member) => member.phone === row.staffPhone
            );
            const wrongPosition =
              profile != null && profile.position !== row.position;
            const positionError = `staff-position-error-${index}`;
            return (
              <li key={index} className="staffing-plan-row">
                <Select
                  aria-label={`Dòng ${index + 1} vị trí`}
                  options={STAFF_POSITIONS.map((value) => ({
                    value,
                    label: STAFF_POSITION_LABEL[value],
                  }))}
                  value={row.position}
                  onValueChange={(position) =>
                    update(index, { position: position as StaffPosition })
                  }
                />
                <div className="l-stack min-w-0 gap-0.5">
                  <Select
                    aria-label={`Dòng ${index + 1} nhân viên`}
                    options={state.staff
                      .filter(
                        (member) =>
                          member.phone === row.staffPhone ||
                          (member.active && member.position === row.position)
                      )
                      .map((member) => ({
                        value: member.phone,
                        label: `${member.name}, ${STAFF_POSITION_LABEL[member.position]}`,
                      }))}
                    placeholder="Chưa có người, chọn"
                    aria-invalid={wrongPosition}
                    aria-describedby={wrongPosition ? positionError : undefined}
                    value={row.staffPhone}
                    onValueChange={(phone) =>
                      update(index, { staffPhone: phone })
                    }
                  />
                  {wrongPosition ? (
                    <small id={positionError} className="field-error">
                      Chọn nhân viên đúng vị trí{" "}
                      {STAFF_POSITION_LABEL[row.position]}.
                    </small>
                  ) : null}
                </div>
                <input
                  className="input"
                  aria-label={`Dòng ${index + 1} nhiệm vụ`}
                  value={row.task}
                  onChange={(event) =>
                    update(index, { task: event.target.value })
                  }
                />
                <TimeSelect
                  id={`shift-${index}-from`}
                  aria-label={`Dòng ${index + 1} bắt đầu`}
                  value={row.from}
                  onChange={(from) => update(index, { from })}
                />
                <TimeSelect
                  id={`shift-${index}-to`}
                  aria-label={`Dòng ${index + 1} kết thúc`}
                  value={row.to}
                  onChange={(to) => update(index, { to })}
                />
                <Button
                  size="sm"
                  variant="text"
                  aria-label={`Bỏ dòng ${index + 1}`}
                  onClick={() => setDraft(draft.filter((_, i) => i !== index))}
                >
                  <CloseIcon size={16} />
                </Button>
              </li>
            );
          })}
        </ol>
        <Pagination {...planPages.pagination} label="Phân trang phân công" />
        <div>
          <Button
            size="sm"
            onClick={() => {
              planPages.pagination.onPageChange(
                Math.floor(draft.length / PAGE_SIZE.EntryLines)
              );
              setDraft([
                ...draft,
                {
                  staffPhone: "",
                  position: STAFF_POSITION.Server,
                  task: "",
                  from:
                    draft.at(-1)?.from ??
                    formatInstantTime(staffWindow(meal, settings).startsAt),
                  to: draft.at(-1)?.to ?? formatInstantTime(meal.endsAt),
                },
              ]);
            }}
          >
            <PlusIcon size={16} />
            Thêm người
          </Button>
        </div>
      </div>

      {submitted && errors.length ? (
        <Alert tone="error">
          <ul className="l-stack gap-0.5">
            {errors.map((error) => (
              <li key={error}>{error}</li>
            ))}
          </ul>
        </Alert>
      ) : null}

      <div className="staffing-actions">
        <span className="text-small text-soft">
          {dirty ? "Có thay đổi chưa lưu." : "Đã lưu."} Số người đề xuất chỉ là
          gợi ý; trùng ca, quá giờ làm hoặc thiếu giờ nghỉ sẽ bị chặn.
        </span>
        <div className="l-row gap-2">
          {dirty && !isProposal ? (
            <Button
              onClick={() => {
                setDraft(saved);
                setSubmitted(false);
              }}
            >
              Hoàn tác
            </Button>
          ) : null}
          <Button variant="primary" disabled={!dirty} onClick={save}>
            Lưu phân công
          </Button>
        </div>
      </div>
    </>
  );
}
