import { Reveal } from "@/components/motion/Reveal";
import { BUSINESS_RULES } from "@/constants/settings";

export function MenuHeader() {
  return (
    <div className="l-stack gap-1.5">
      <Reveal as="h1" variant="up" immediate className="h1-page">
        Thực đơn
      </Reveal>
      <p className="text-soft">
        Giá tính cho một bàn {BUSINESS_RULES.guestsPerStandardTable} người. Bàn
        nhiều người hơn được tính thêm theo số người.
      </p>
    </div>
  );
}
