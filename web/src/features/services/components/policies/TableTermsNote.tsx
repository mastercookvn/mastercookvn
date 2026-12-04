import { Alert } from "@/components/ui/Alert";
import type { BusinessSettings } from "@/constants/settings";
import { STAFF_POSITION } from "@/constants/staffing";
import { suggestedStaff } from "@/lib/backend/rules";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

const EXAMPLE = { servingTables: 30, rounds: 3 };

export function TableTermsNote({ settings }: { settings: BusinessSettings }) {
  const setupTables = EXAMPLE.servingTables / EXAMPLE.rounds;
  const servers = suggestedStaff(
    { servingTables: EXAMPLE.servingTables, setupTables },
    settings
  )[STAFF_POSITION.Server];
  return (
    <Alert id={SITE_ANCHOR.policyTables} tone="info">
      Giá món tính theo số bàn ăn. Nếu khách ngồi theo nhiều lượt, bạn chỉ cần
      bày ít bàn hơn. Ví dụ {EXAMPLE.servingTables} bàn ăn chia {EXAMPLE.rounds}{" "}
      lượt chỉ cần bày {setupTables} bàn và khoảng {servers} nhân viên phục vụ.
    </Alert>
  );
}
