"use client";

import { useCallback } from "react";

import { Alert } from "@/components/ui/Alert";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";
import { apiErrorMessage } from "@/lib/api/error";
import { getTargetFoodCostSuggestion } from "@/lib/api/inventory";
import { formatPercent } from "@/lib/format";

import { formatMonth } from "../../lib/inventoryMonth";
import { isKnown } from "../../lib/useInventory";

/** UC-KHO-03 5a / UC-DM-07: read-only; the manager changes the target in Cài đặt › Tham số nghiệp vụ. */
export function TargetFoodCostSuggestion({ month }: { month: string }) {
  const load = useCallback(() => getTargetFoodCostSuggestion(month), [month]);
  const { state } = useApiResource(load);

  if (state.status === RESOURCE_STATUS.Loading) return null;
  if (state.status === RESOURCE_STATUS.Failed) {
    return <Alert tone="error">{apiErrorMessage(state.error)}</Alert>;
  }

  const suggestion = state.data;
  const current = suggestion.currentTargetFoodCost;
  const suggested = suggestion.suggestedTargetFoodCost;
  const currentText = isKnown(current) ? formatPercent(current, 0) : "hiện tại";
  const nextMonth = suggestion.suggestedForMonth
    ? formatMonth(suggestion.suggestedForMonth)
    : "";

  return (
    <Alert tone="info">
      {isKnown(suggested)
        ? `Có thể dùng food cost thực tế ${formatPercent(suggested)} làm mục tiêu tháng ${nextMonth}, giữ ${currentText}`
        : `Tháng này chưa có food cost thực tế dương nên chưa có gợi ý. Giữ mục tiêu ${currentText}`}{" "}
      hoặc nhập mức khác trong Cài đặt › Tham số nghiệp vụ. Hệ thống không tự
      ghi đè mục tiêu.
    </Alert>
  );
}
