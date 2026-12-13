// Inventory months are "yyyy-MM" in Vietnam time, the format of the inventory API.

const MONTH_PATTERN = /^(\d{4})-(0[1-9]|1[0-2])$/;

export const isMonth = (text: string | null): text is string =>
  text !== null && MONTH_PATTERN.test(text);

export const monthOf = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;

export function shiftMonth(month: string, delta: number): string {
  const [year, monthNumber] = month.split("-").map(Number);
  return monthOf(new Date(year, monthNumber - 1 + delta, 1));
}

export const previousMonth = (month: string) => shiftMonth(month, -1);

/** "2026-11" → "11/2026". */
export function formatMonth(month: string): string {
  const [year, monthNumber] = month.split("-");
  return `${monthNumber}/${year}`;
}

/** "1,5" or "1.5" → 1.5; null when empty or not a number. Quantities keep up to six decimals. */
export function parseQuantity(text: string): number | null {
  const normalized = text.trim().replace(",", ".");
  if (normalized === "" || !/^\d+(\.\d{0,6})?$/.test(normalized)) return null;
  return Number(normalized);
}

/** 1.5 → "1,5", for quantities shown in inputs. */
export const formatQuantity = (value: number) =>
  String(value).replace(".", ",");

/** "2026-02" → "2026-02-01", the inclusive LocalDate bounds of a month's purchase list. */
export const firstDayOf = (month: string) => `${month}-01`;

export function lastDayOf(month: string): string {
  const [year, monthNumber] = month.split("-").map(Number);
  const days = new Date(year, monthNumber, 0).getDate();
  return `${month}-${String(days).padStart(2, "0")}`;
}
