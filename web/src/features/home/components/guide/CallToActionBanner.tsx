import { MediaImage } from "@/components/ui/MediaImage";
import { MEDIA_FOLDER, mediaKey } from "@/lib/media";
import Link from "next/link";

import { ArrowIcon } from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { ScrollParallax } from "@/components/motion/ScrollParallax";
import { buttonVariants } from "@/components/ui/buttonVariants";
import { ROUTES } from "@/constants/routes";

export function CallToActionBanner() {
  return (
    <section className="cta on-navy">
      <ScrollParallax factor={0.1} className="media cta-media">
        <MediaImage
          imageKey={mediaKey(MEDIA_FOLDER.Scenes, "cta.jpg")}
          alt=""
          sizes="100vw"
        />
      </ScrollParallax>
      <div className="cta-inner">
        <Reveal as="span" variant="fade" className="eyebrow">
          Đặt tiệc
        </Reveal>
        <Reveal as="h2" variant="up">
          Xem giá cho bữa tiệc của bạn
        </Reveal>
        <Reveal as="p" variant="up" delayMs={120}>
          Chọn ngày, số bàn và món ăn để có giá ngay. Chưa cần đặt cọc.
        </Reveal>
        <Reveal variant="up" delayMs={240}>
          <Link
            href={ROUTES.booking}
            className={buttonVariants({ variant: "inverse", size: "lg" })}
          >
            Tính giá tiệc <ArrowIcon size={16} className="btn-arrow" />
          </Link>
        </Reveal>
      </div>
    </section>
  );
}
