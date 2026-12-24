"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { DataTable } from "@/components/ui/DataTable";
import { ExportButton } from "@/components/ui/ExportButton";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { TextareaField } from "@/components/ui/TextareaField";
import { useToast } from "@/components/ui/Toast";
import { num } from "@/components/ui/tableColumns";
import { EQUIPMENT_ISSUE_STATUS, MEAL_STATUS } from "@/constants/statuses";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { confirmMealCount } from "@/lib/remote/operations";
import {
  countCompensation,
  countLineProblem,
  formatInstant,
} from "@/lib/backend/rules";
import { countReportOf, issueOf } from "@/lib/backend/selectors";
import type { CountLine, EquipmentIssue, Meal } from "@/lib/backend/types";
import type { DemoState } from "@/lib/demoStore";
import { formatMoney, formatPercent } from "@/lib/format";

import { useOperationMeal } from "../../lib/operationMeals";
import { MealStageNotice } from "../MealStageNotice";

type EditableKey = "good" | "damaged" | "lost" | "customerLiable";

const EDITABLE: { key: EditableKey; label: string }[] = [
  { key: "good", label: "Tốt" },
  { key: "damaged", label: "Hư" },
  { key: "lost", label: "Mất" },
  { key: "customerLiable", label: "Khách chịu" },
];

/** Counting starts from "everything came back good"; staff only types the exceptions. */
const blankLines = (
  state: DemoState,
  meal: Meal,
  issue: EquipmentIssue
): CountLine[] =>
  issue.lines.map((line) => ({
    equipmentName: line.equipmentName,
    issued: line.quantity,
    good: line.quantity,
    damaged: 0,
    lost: 0,
    customerLiable: 0,
    compensationPrice:
      meal.compensationPrices[line.equipmentName] ??
      state.equipment.find((item) => item.name === line.equipmentName)
        ?.compensation ??
      0,
  }));

function CountTable({
  lines,
  onChange,
}: {
  lines: CountLine[];
  onChange?: (lines: CountLine[]) => void;
}) {
  const settings = useBusinessSettings();
  return (
    <DataTable
      searchable={false}
      columns={[
        "Dụng cụ",
        num("Đã xuất"),
        ...EDITABLE.map(({ label }) => num(label)),
        num("Giá chốt"),
        num("Bồi thường"),
        ...(onChange ? ["Kiểm tra"] : []),
      ]}
      rows={lines.map((line, lineIndex) => {
        const problem = countLineProblem(line, settings);
        return [
          line.equipmentName,
          line.issued,
          ...EDITABLE.map(({ key, label }) =>
            onChange ? (
              <input
                key={key}
                id={`count-${lineIndex}-${key}`}
                inputMode="numeric"
                className={problem ? "input-cell has-error" : "input-cell"}
                value={String(line[key])}
                aria-label={`${label} ${line.equipmentName}`}
                onFocus={(event) => event.currentTarget.select()}
                onChange={(event) =>
                  onChange(
                    lines.map((current, index) =>
                      index === lineIndex
                        ? {
                            ...current,
                            [key]:
                              Number(event.target.value.replace(/\D/g, "")) ||
                              0,
                          }
                        : current
                    )
                  )
                }
              />
            ) : (
              line[key]
            )
          ),
          formatMoney(line.compensationPrice),
          formatMoney(line.customerLiable * line.compensationPrice),
          ...(onChange
            ? [
                problem ? (
                  <span key="check" className="field-error">
                    {problem}
                  </span>
                ) : (
                  <Badge key="check" tone="good">
                    Khớp
                  </Badge>
                ),
              ]
            : []),
        ];
      })}
      foot={
        <>
          <td colSpan={8}>Tổng bồi thường khách chịu</td>
          <td className="is-num">{formatMoney(countCompensation(lines))}</td>
          {onChange ? <td /> : null}
        </>
      }
    />
  );
}

/** UC-KHO-07: one report per issued slip, also for a cancelled meal whose equipment went out. */
export function CountPanel({ id }: { id: string }) {
  const { state, meal } = useOperationMeal(id);
  if (!meal) return null;
  const report = countReportOf(state, meal.id);
  const issue = issueOf(state, meal.id);

  if (report) {
    const total = countCompensation(report.lines);
    return (
      <>
        <PanelHeader title="Biên bản kiểm đếm" subtitle={meal.name} />
        <Alert tone="good">
          Biên bản xác nhận lúc {formatInstant(report.confirmedAt)}
          {total > 0
            ? `. Bồi thường ${formatMoney(total)} được cộng vào quyết toán bữa.`
            : ". Không phát sinh bồi thường."}
        </Alert>
        <CountTable lines={report.lines} />
        {report.note ? (
          <p className="text-small text-soft">Ghi chú: {report.note}</p>
        ) : null}
      </>
    );
  }
  const counting =
    meal.status === MEAL_STATUS.AwaitingCount ||
    meal.status === MEAL_STATUS.Cancelled;
  if (!issue || issue.status !== EQUIPMENT_ISSUE_STATUS.Issued || !counting) {
    return (
      <MealStageNotice message="Biên bản kiểm đếm mở sau khi kết thúc phục vụ, cho bữa đã xuất dụng cụ." />
    );
  }
  return (
    <CountForm
      key={meal.id}
      meal={meal}
      initial={blankLines(state, meal, issue)}
    />
  );
}

function CountForm({ meal, initial }: { meal: Meal; initial: CountLine[] }) {
  const showToast = useToast();
  const [lines, setLines] = useState(initial);
  const [note, setNote] = useState("");
  const settings = useBusinessSettings();
  const problems = lines.filter(
    (line) => countLineProblem(line, settings) !== null
  );

  return (
    <>
      <PanelHeader
        title="Biên bản kiểm đếm"
        subtitle={meal.name}
        actions={
          <ExportButton
            fileName={`bien-ban-kiem-dem-${meal.id.slice(0, 8)}`}
            columns={[
              "Dụng cụ",
              "Đã xuất",
              "Tốt",
              "Hư",
              "Mất",
              "Khách chịu",
              "Giá chốt (đ)",
              "Bồi thường (đ)",
            ]}
            rows={lines.map((line) => [
              line.equipmentName,
              line.issued,
              line.good,
              line.damaged,
              line.lost,
              line.customerLiable,
              line.compensationPrice,
              line.customerLiable * line.compensationPrice,
            ])}
          />
        }
      />
      <CountTable lines={lines} onChange={setLines} />
      <p className="text-small text-soft">
        Hư và mất không quá{" "}
        {formatPercent(settings.compensationExemptLossRate, 0)} số xuất thì
        khách không phải bồi thường. Hư do nhân viên ghi khách chịu bằng 0.
      </p>

      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Ghi chú</h3>
        <TextareaField
          id="count-note"
          label="Ghi chú"
          placeholder="2 bát sứ vỡ khi khách dọn bàn"
          value={note}
          onChange={(event) => setNote(event.target.value)}
        />
      </section>

      <div className="form-actions">
        <Button
          variant="primary"
          disabled={problems.length > 0}
          onClick={async () => {
            const outcome = await confirmMealCount(meal.id, lines, note);
            showToast(
              outcome.ok
                ? "Đã xác nhận biên bản. Kho đã cập nhật số tốt, hư và mất."
                : outcome.errors[0],
              outcome.ok ? "success" : "error"
            );
          }}
        >
          Xác nhận biên bản
        </Button>
      </div>
    </>
  );
}
