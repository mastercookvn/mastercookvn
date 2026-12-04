"use client";

import { useState } from "react";

import { Mascot, type MascotMood } from "@/components/brand/Mascot";
import { ArrowIcon } from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { ROUTES } from "@/constants/routes";
import type { BusinessSettings } from "@/constants/settings";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { formatPercent } from "@/lib/format";

import { SectionHeading } from "../SectionHeading";

type GuideStep = { title: string; hint: string; say: string; mood: MascotMood };

const stepsFor = (settings: BusinessSettings): GuideStep[] => [
  {
    title: "Chọn món",
    hint: "Xem giá ngay",
    say: "Chọn ngày, số bàn và món ăn. Giá hiện ra ngay, chưa cần đăng nhập.",
    mood: "happy",
  },
  {
    title: "Gửi đơn",
    hint: "Chúng tôi gọi lại",
    say: "Gửi đơn xong, mình gọi cho bạn trong ngày để hỏi về địa điểm.",
    mood: "info",
  },
  {
    title: "Đặt cọc",
    hint: "Giữ lịch tiệc",
    say: `Đồng ý hợp đồng và cọc từ ${formatPercent(settings.minimumDepositRate, 0)} trong ${settings.temporaryHoldHours} giờ để giữ lịch.`,
    mood: "info",
  },
  {
    title: "Đón khách",
    hint: "Tận hưởng bữa tiệc",
    say: "Đến ngày tiệc, chúng tôi mang món đến, phục vụ và dọn dẹp.",
    mood: "happy",
  },
];

export function BookingGuide() {
  const steps = stepsFor(useBusinessSettings());
  const [active, setActive] = useState(0);
  const step = steps[active];

  return (
    <section className="band booking-guide">
      <div className="block-inner">
        <div className="booking-guide-grid">
          <Reveal variant="up" className="booking-guide-host">
            <SectionHeading eyebrow="Đặt tiệc" title="Cách đặt tiệc" />
            <p key={active} className="speech-bubble" aria-live="polite">
              <b>
                Bước {active + 1}: {step.title}
              </b>
              {step.say}
            </p>
            <Mascot
              key={`mascot-${active}`}
              mood={step.mood}
              size={148}
              className="booking-guide-mascot"
            />
            <ButtonLink href={ROUTES.booking} variant="primary">
              Bắt đầu đặt tiệc <ArrowIcon size={16} className="btn-arrow" />
            </ButtonLink>
          </Reveal>

          <ol
            className="booking-guide-steps"
            style={{ "--progress": active / (steps.length - 1) } as object}
          >
            {steps.map((item, index) => (
              <Reveal
                key={item.title}
                as="li"
                variant="up"
                delayMs={index * 100}
              >
                <button
                  type="button"
                  className="booking-guide-step"
                  aria-pressed={index === active}
                  onClick={() => setActive(index)}
                  onPointerEnter={() => setActive(index)}
                  onFocus={() => setActive(index)}
                >
                  <i>{index + 1}</i>
                  <b>{item.title}</b>
                  <small>{item.hint}</small>
                  <ArrowIcon size={18} className="booking-guide-step-arrow" />
                </button>
              </Reveal>
            ))}
          </ol>
        </div>
      </div>
    </section>
  );
}
