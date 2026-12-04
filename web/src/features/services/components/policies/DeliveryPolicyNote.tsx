import type { BusinessSettings } from "@/constants/settings";
import { formatMoney, formatPercent } from "@/lib/format";
import { SITE_ANCHOR } from "@/constants/siteAnchors";

export function DeliveryPolicyNote({
  settings,
}: {
  settings: BusinessSettings;
}) {
  return (
    <p id={SITE_ANCHOR.policyDelivery} className="text-small text-soft">
      Miễn phí vận chuyển trong {settings.freeDeliveryRadiusKm} km; xa hơn tính{" "}
      {formatMoney(settings.deliveryFeePerKm)} mỗi km vượt. Nhận đặt tiệc trước
      ít nhất {settings.minimumAdvanceBookingDays} ngày và không quá{" "}
      {settings.maximumAdvanceBookingDays} ngày. Giá đã gồm thuế{" "}
      {formatPercent(settings.taxRate, 0)}.
    </p>
  );
}
