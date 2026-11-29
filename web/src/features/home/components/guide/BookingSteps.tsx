import { Reveal } from "@/components/motion/Reveal";

import { SectionHeading } from "@/features/home/components/SectionHeading";

const STEPS = [
  ["Chọn món, xem giá", "Biết ngay chi phí dự kiến cho từng bữa."],
  ["Gửi đơn", "Chúng tôi gọi lại để hỏi thêm về địa điểm tổ chức."],
  ["Đồng ý và đặt cọc", "Đồng ý hợp đồng và đặt cọc trong 24 giờ."],
  ["Đón khách", "Chúng tôi mang món đến, phục vụ và dọn dẹp."],
];

export function BookingSteps() {
  return (
    <section className="band bg-blue-50">
      <div className="block-inner">
        <SectionHeading eyebrow="Đặt tiệc" title="Cách đặt tiệc" />
        <div className="steps">
          {STEPS.map(([title, description], index) => (
            <Reveal
              key={title}
              variant="up"
              delayMs={index * 100}
              className="step"
            >
              <i>{index + 1}</i>
              <b>{title}</b>
              <span className="text-soft text-small">{description}</span>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
