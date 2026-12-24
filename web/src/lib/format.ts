const LOCALE = "vi-VN";

export function formatMoney(amount: number): string {
  return `${Math.round(amount).toLocaleString(LOCALE)} đ`;
}

export function formatNumber(value: number): string {
  return value.toLocaleString(LOCALE);
}

/** Money being typed: digits are grouped and a cleared box stays empty. */
export function formatAmountText(text: string): string {
  const digits = text.replace(/\D/g, "");
  return digits === "" ? "" : formatNumber(Number(digits));
}

export function formatPercent(ratio: number, fractionDigits = 1): string {
  return `${(ratio * 100).toFixed(fractionDigits).replace(".", ",")}%`;
}

export function formatDecimal(value: number): string {
  return String(value).replace(".", ",");
}

/** At most one decimal, so a set target reads "35%" and a measured one "31,2%". */
export const formatRate = (ratio: number) =>
  `${formatDecimal(Math.round(ratio * 1000) / 10)}%`;

export const WEEKDAY_NAMES = [
  "Chủ nhật",
  "Thứ hai",
  "Thứ ba",
  "Thứ tư",
  "Thứ năm",
  "Thứ sáu",
  "Thứ bảy",
];

/** "14/12/2026", the date format typed and stored across the app. */
export function formatDayMonthYear(date: Date): string {
  return `${String(date.getDate()).padStart(2, "0")}/${String(date.getMonth() + 1).padStart(2, "0")}/${date.getFullYear()}`;
}

/** Local date of "dd/MM/yyyy", or null when it is not a real calendar day. */
export function parseDayMonthYear(text: string): Date | null {
  const match = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(text.trim());
  if (!match) return null;
  const [day, month, year] = match.slice(1).map(Number);
  const date = new Date(year, month - 1, day);
  return date.getDate() === day && date.getMonth() === month - 1 ? date : null;
}

/** "14/12/2026" → "2026-12-14", the LocalDate format of the API; null when invalid. */
export function toIsoDate(dayMonthYear: string): string | null {
  const date = parseDayMonthYear(dayMonthYear);
  if (!date) return null;
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

/** "2026-12-14" from the API → "14/12/2026"; null when invalid. */
export function fromIsoDate(isoDate: string): string | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate);
  if (!match) return null;
  const [year, month, day] = match.slice(1);
  const dayMonthYear = `${day}/${month}/${year}`;
  return parseDayMonthYear(dayMonthYear) ? dayMonthYear : null;
}

const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/;
const MINUTES_PER_DAY = 24 * 60;

const formatClock = (minutes: number) =>
  `${String(Math.floor(minutes / 60)).padStart(2, "0")}:${String(minutes % 60).padStart(2, "0")}`;

/** "17:30", the 24-hour time typed and stored across the app. */
export const isTime = (text: string) => TIME_PATTERN.test(text);

/**
 * Shapes what is being typed into "HH:mm": "1730" → "17:30", "9" → "09".
 * An hour that cannot start with the first digit gets its leading zero.
 */
export function maskTime(text: string): string {
  const [before, after] = text.split(":");
  if (after !== undefined) {
    const hours = before.replace(/\D/g, "").slice(-2);
    const minutes = after.replace(/\D/g, "").slice(0, 2);
    return `${hours.padStart(2, "0")}:${minutes}`;
  }
  const typed = before.replace(/\D/g, "");
  const digits = (Number(typed[0]) > 2 ? `0${typed}` : typed).slice(0, 4);
  return digits.length > 2
    ? `${digits.slice(0, 2)}:${digits.slice(2)}`
    : digits;
}

/** Completes a typed time on leaving the field: "9" → "09:00", "17:3" → "17:30"; null when not a time of day. */
export function normalizeTime(text: string): string | null {
  const match = /^(\d{1,2})(?::(\d{0,2}))?$/.exec(text.trim());
  if (!match) return null;
  const hours = Number(match[1]);
  const minutes = Number((match[2] ?? "").padEnd(2, "0"));
  if (hours > 23 || minutes > 59) return null;
  return formatClock(hours * 60 + minutes);
}

/** The next time on a `step`-minute grid, later (+1) or earlier (-1), wrapping past midnight. */
export function stepTime(
  time: string,
  step: number,
  direction: 1 | -1
): string {
  const [hours, minutes] = time.split(":").map(Number);
  const slots = (hours * 60 + minutes) / step;
  const next =
    (direction > 0 ? Math.floor(slots) + 1 : Math.ceil(slots) - 1) * step;
  return formatClock(
    ((next % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
  );
}

/** "3 giờ 30 phút" between two times of one day; null when the end is not later. */
export function formatDuration(start: string, end: string): string | null {
  if (!isTime(start) || !isTime(end)) return null;
  const toMinutes = (time: string) => {
    const [hours, minutes] = time.split(":").map(Number);
    return hours * 60 + minutes;
  };
  const total = toMinutes(end) - toMinutes(start);
  if (total <= 0) return null;
  const hours = Math.floor(total / 60);
  const minutes = total % 60;
  return [hours ? `${hours} giờ` : null, minutes ? `${minutes} phút` : null]
    .filter(Boolean)
    .join(" ");
}

/** "Thứ hai, 14/12/2026" */
export function formatWeekdayDate(date: Date): string {
  return `${WEEKDAY_NAMES[date.getDay()]}, ${formatDayMonthYear(date)}`;
}
