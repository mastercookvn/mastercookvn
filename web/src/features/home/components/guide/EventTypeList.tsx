"use client";

import type { ComponentType } from "react";

import {
  CakeIcon,
  FireIcon,
  FlowerIcon,
  HomeIcon,
  RingsIcon,
  TeamIcon,
  type IconProps,
} from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { useDemoState } from "@/lib/demoStore";

import { SectionHeading } from "@/features/home/components/SectionHeading";

const EVENT_ICONS: Record<string, ComponentType<IconProps>> = {
  "Cưới hỏi": RingsIcon,
  "Sinh nhật": CakeIcon,
  Giỗ: FlowerIcon,
  "Tất niên": FireIcon,
  "Tân gia": HomeIcon,
  "Họp mặt": TeamIcon,
};

export function EventTypeList() {
  const eventTypes = useDemoState((state) => state.eventTypes);

  if (!eventTypes.length) return null;

  return (
    <section className="band">
      <div className="block-inner">
        <SectionHeading
          eyebrow="Loại tiệc"
          title="Các loại tiệc chúng tôi nhận"
        />
        <div className="event-types">
          {eventTypes.map((name, index) => {
            const Icon = EVENT_ICONS[name] ?? FlowerIcon;
            return (
              <Reveal
                key={name}
                variant="up"
                delayMs={index * 70}
                className="event-type"
              >
                <Icon size={30} />
                {name}
              </Reveal>
            );
          })}
        </div>
        <p className="text-soft">
          Bạn chuẩn bị địa điểm tổ chức. Chúng tôi không cho thuê mặt bằng.
        </p>
      </div>
    </section>
  );
}
