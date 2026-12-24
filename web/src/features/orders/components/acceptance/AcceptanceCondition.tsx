import { Badge } from "@/components/ui/Badge";
import type { BadgeTone } from "@/constants/labels";

export function AcceptanceCondition({
  label,
  tone,
  note,
}: {
  label: string;
  tone: BadgeTone;
  note: string;
}) {
  return (
    <div className="check-row">
      <span>{label}</span>
      <Badge tone={tone}>{note}</Badge>
    </div>
  );
}
