import { ArrowIcon } from "@/components/icons";
import { LineReveal } from "@/components/motion/LineReveal";
import { Reveal } from "@/components/motion/Reveal";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { ROUTES } from "@/constants/routes";

import { HeroShowcase } from "./HeroShowcase";

const TITLE_LINES = ["Tiệc ngon,", "phục vụ tận nơi."];

export function HeroSection() {
  return (
    <section className="hero">
      <HeroShowcase>
        <div className="hero-copy">
          <Reveal
            as="span"
            variant="fade"
            immediate
            delayMs={200}
            className="eyebrow"
          >
            Nấu tiệc lưu động
          </Reveal>
          <h1>
            <LineReveal lines={TITLE_LINES} startMs={300} immediate />
          </h1>
          <Reveal
            as="p"
            variant="up"
            immediate
            delayMs={700}
            className="hero-lead"
          >
            Nấu tại bếp, mang đến nơi bạn chọn.
          </Reveal>
          <Reveal variant="up" immediate delayMs={850} className="l-row gap-5">
            <ButtonLink href={ROUTES.booking} variant="inverse" size="lg">
              Tính giá tiệc <ArrowIcon size={16} className="btn-arrow" />
            </ButtonLink>
            <ButtonLink href={ROUTES.menu} variant="text">
              Xem thực đơn
            </ButtonLink>
          </Reveal>
        </div>
      </HeroShowcase>
    </section>
  );
}
