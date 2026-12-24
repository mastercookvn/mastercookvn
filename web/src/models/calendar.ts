import type { BadgeTone } from "@/constants/labels";

export type CalendarEvent = {
  id: string;
  /** ISO date, yyyy-mm-dd. */
  date: string;
  time: string;
  endTime: string;
  title: string;
  tables: number;
  address: string;
  tone: BadgeTone;
  href: string;
};
