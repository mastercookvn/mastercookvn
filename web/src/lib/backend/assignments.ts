// UC-NS-02 roster checks shown while editing; the API enforces them again on save.
import { STAFF_POSITION_LABEL, type StaffPosition } from "@/constants/staffing";
import { MEAL_STATUS } from "@/constants/statuses";
import type { DemoState } from "@/lib/demoStore";

import { staffWindow } from "./capacity";
import { hoursBetween, overlaps } from "./rules";
import type { Instant } from "./types";

export type AssignmentInput = {
  staffPhone: string;
  position: StaffPosition;
  task: string;
  startsAt: Instant;
  endsAt: Instant;
};

const isBefore = (first: string, second: string) =>
  Date.parse(first) < Date.parse(second);

export function assignmentErrors(
  state: DemoState,
  mealId: string,
  rows: AssignmentInput[]
): string[] {
  const meal = state.meals.find((item) => item.id === mealId);
  if (!meal) return ["Không tìm thấy bữa."];
  if (meal.status !== MEAL_STATUS.Confirmed) {
    return ["Chỉ phân công cho bữa đã xác nhận."];
  }
  const settings = state.businessSettings.values;
  const latestStart = staffWindow(meal, settings).startsAt;
  const others = state.staffAssignments.filter(
    (assignment) => assignment.mealId !== mealId
  );
  const errors: string[] = [];
  rows.forEach((row, index) => {
    const label = `Dòng ${index + 1}`;
    const member = state.staff.find((staff) => staff.phone === row.staffPhone);
    if (!member) {
      errors.push(`${label}: chọn nhân viên.`);
      return;
    }
    if (!member.active) {
      errors.push(`${label}: ${member.name} đã ngưng làm.`);
      return;
    }
    if (member.position !== row.position) {
      errors.push(
        `${label}: ${member.name} không đúng vị trí ${STAFF_POSITION_LABEL[row.position]}.`
      );
      return;
    }
    if (!isBefore(row.startsAt, row.endsAt)) {
      errors.push(`${label}: giờ kết thúc phải sau giờ bắt đầu.`);
      return;
    }
    if (isBefore(latestStart, row.startsAt)) {
      errors.push(
        `${label}: ${member.name} phải có mặt trước giờ tiệc ít nhất ${settings.staffArrivalBeforeHours} giờ.`
      );
    }
    const shifts = [
      ...others.filter((item) => item.staffPhone === row.staffPhone),
      ...rows.filter(
        (item, other) => other !== index && item.staffPhone === row.staffPhone
      ),
    ];
    if (shifts.some((shift) => overlaps(shift, row))) {
      errors.push(`${label}: ${member.name} bị trùng ca.`);
    }
    const day = row.startsAt.slice(0, 10);
    const hours = [...shifts, row]
      .filter((shift) => shift.startsAt.slice(0, 10) === day)
      .reduce(
        (sum, shift) => sum + hoursBetween(shift.startsAt, shift.endsAt),
        0
      );
    if (hours > settings.maximumWorkingHoursPerDay) {
      errors.push(
        `${label}: ${member.name} vượt ${settings.maximumWorkingHoursPerDay} giờ làm trong ngày.`
      );
    }
    const tooClose = shifts.some((shift) => {
      const gap = isBefore(shift.endsAt, row.startsAt)
        ? hoursBetween(shift.endsAt, row.startsAt)
        : hoursBetween(row.endsAt, shift.startsAt);
      return gap >= 0 && gap < settings.minimumRestHoursBetweenShifts;
    });
    if (tooClose) {
      errors.push(
        `${label}: ${member.name} cần nghỉ ít nhất ${settings.minimumRestHoursBetweenShifts} giờ giữa hai ca.`
      );
    }
  });
  return errors;
}
