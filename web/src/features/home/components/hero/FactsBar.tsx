import { Reveal } from "@/components/motion/Reveal";
import { BUSINESS_SETTINGS } from "@/constants/settings";

const FACTS = [
  ["10 người", "Mỗi bàn"],
  ["Từ 6 món", "Khi tự chọn món"],
  ["Nhiều bữa", "Đặt chung một lần"],
  [
    `Cọc từ ${BUSINESS_SETTINGS.minimumDepositRate * 100}%`,
    `Trả trong ${BUSINESS_SETTINGS.holdHours} giờ`,
  ],
  [`Trong ${BUSINESS_SETTINGS.serviceRadiusKm} km`, "Phạm vi phục vụ"],
];

export function FactsBar() {
  return (
    <section className="facts">
      <div className="facts-inner">
        {FACTS.map(([value, label], index) => (
          <Reveal
            key={value}
            variant="up"
            immediate
            delayMs={1100 + index * 80}
            className="fact"
          >
            <b>{value}</b>
            <span>{label}</span>
          </Reveal>
        ))}
      </div>
    </section>
  );
}
