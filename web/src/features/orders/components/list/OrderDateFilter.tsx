import { EventDatePicker } from "@/components/ui/EventDatePicker";

/** Party dates to keep, as "dd/MM/yyyy"; an empty side is open. */
export type DateRange = { from: string; to: string };

export function OrderDateFilter({
  range,
  onChange,
}: {
  range: DateRange;
  onChange: (range: DateRange) => void;
}) {
  return (
    <div
      className="order-date-filter"
      role="group"
      aria-label="Lọc theo ngày tiệc"
    >
      <EventDatePicker
        id="orders-from"
        filterLabel="Từ ngày"
        value={range.from}
        onChange={(from) => onChange({ ...range, from })}
      />
      <EventDatePicker
        id="orders-to"
        filterLabel="Đến ngày"
        value={range.to}
        onChange={(to) => onChange({ ...range, to })}
      />
    </div>
  );
}
