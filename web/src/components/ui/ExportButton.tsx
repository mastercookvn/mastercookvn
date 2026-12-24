"use client";

import { DownloadIcon } from "@/components/icons";
import { formatDayMonthYear } from "@/lib/format";
import { downloadExcel, excelFileName } from "@/lib/xlsx/download";
import type { SheetCell } from "@/lib/xlsx/workbook";

import { Button } from "./Button";
import { useToast } from "./Toast";

/** Exports raw values (not formatted money) so the sheet can still be summed in Excel. */
export function ExportButton({
  title,
  columns,
  rows,
  label = "Xuất Excel",
}: {
  /** What the file holds, in Vietnamese: heads the sheet and names the file. */
  title: string;
  columns: string[];
  rows: SheetCell[][];
  label?: string;
}) {
  const showToast = useToast();

  return (
    <Button
      disabled={rows.length === 0}
      onClick={() => {
        const today = formatDayMonthYear(new Date());
        const fileName = excelFileName(`${title} (xuất ngày ${today})`);
        downloadExcel(fileName, {
          title,
          subtitle: `Ngày xuất: ${today} · ${rows.length} dòng`,
          columns,
          rows,
        });
        showToast(`Đã xuất file “${fileName}”`);
      }}
    >
      <DownloadIcon size={18} />
      {label}
    </Button>
  );
}
