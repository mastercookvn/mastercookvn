import { buildWorkbook, XLSX_MIME, type Sheet } from "./workbook";

/** File names keep Vietnamese; only characters file systems reject are replaced. */
export const excelFileName = (name: string) =>
  `${name.replace(/[\\/:*?"<>|]/g, "-").trim()}.xlsx`;

export function downloadExcel(fileName: string, sheet: Sheet) {
  const blob = new Blob([buildWorkbook(sheet)], { type: XLSX_MIME });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = fileName;
  link.style.display = "none";
  document.body.append(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 0);
}
