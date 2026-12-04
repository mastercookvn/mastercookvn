import { ArrowIcon } from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { buttonVariants } from "@/components/ui/buttonVariants";
import { ROUTES } from "@/constants/routes";
import Link from "next/link";

import { SectionHeading } from "@/features/home/components/SectionHeading";

import { FeaturedMenuSetGrid } from "./FeaturedMenuSetGrid";

export function FeaturedMenuSets() {
  return (
    <section className="band">
      <div className="block-inner">
        <SectionHeading
          eyebrow="Thực đơn"
          title="Set thực đơn có sẵn"
          action={
            <Reveal variant="fade">
              <Link href={ROUTES.menu} className={buttonVariants()}>
                Xem thực đơn <ArrowIcon size={16} className="btn-arrow" />
              </Link>
            </Reveal>
          }
        />
        <FeaturedMenuSetGrid />
      </div>
    </section>
  );
}
