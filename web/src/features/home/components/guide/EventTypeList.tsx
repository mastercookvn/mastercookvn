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

import { SectionHeading } from "@/features/home/components/SectionHeading";

/** Examples for the home page only; the event type of a meal stays free text (BR01). */
const EVENT_TYPES: [string, ComponentType<IconProps>][] = [
  ["Cưới hỏi", RingsIcon],
  ["Sinh nhật", CakeIcon],
  ["Giỗ", FlowerIcon],
  ["Tất niên", FireIcon],
  ["Tân gia", HomeIcon],
  ["Họp mặt", TeamIcon],
];

export function EventTypeList() {
  return (
    <section className="band">
      <div className="block-inner">
        <SectionHeading
          eyebrow="Loại tiệc"
          title="Các loại tiệc chúng tôi nhận"
        />
        <div className="event-types">
          {EVENT_TYPES.map(([name, Icon], index) => {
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
