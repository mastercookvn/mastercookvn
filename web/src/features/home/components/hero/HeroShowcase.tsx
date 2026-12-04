"use client";

import { useState, type ReactNode } from "react";

import { Mascot } from "@/components/brand/Mascot";
import { PauseIcon, PlayIcon } from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { ScrollParallax } from "@/components/motion/ScrollParallax";
import { MediaImage } from "@/components/ui/MediaImage";

import { MEDIA_FOLDER, mediaKey } from "@/lib/media";
import { BUSINESS_RULES, type BusinessSettings } from "@/constants/settings";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { formatPercent } from "@/lib/format";

const SLIDES = [
  "home1.jpg",
  "hero.jpg",
  "journey1.jpg",
  "journey2.jpg",
  "journey3.jpg",
];

const tipsFor = (settings: BusinessSettings) => [
  `Mỗi bàn ăn dành cho ${BUSINESS_RULES.guestsPerStandardTable} người.`,
  `Tự chọn từ ${settings.recommendedDishCount} món trở lên.`,
  "Đặt nhiều bữa trong một lần.",
  `Cọc từ ${formatPercent(settings.minimumDepositRate, 0)}, trong ${settings.temporaryHoldHours} giờ.`,
  `Phục vụ trong bán kính ${settings.referenceRadiusKm} km.`,
];

/** Each slide pairs a photo with one mascot tip; the progress bar drives both. */
export function HeroShowcase({ children }: { children: ReactNode }) {
  const tips = tipsFor(useBusinessSettings());
  const [active, setActive] = useState(0);
  const [paused, setPaused] = useState(false);

  return (
    <>
      <ScrollParallax factor={0.14} className="hero-slides">
        <Reveal variant="wipe" immediate className="hero-slides-clip">
          {SLIDES.map((file, index) => (
            <span
              key={file}
              className={
                index === active ? "hero-slide is-active" : "hero-slide"
              }
            >
              <MediaImage
                imageKey={mediaKey(MEDIA_FOLDER.Scenes, file)}
                alt=""
                priority={index === 0}
                sizes="100vw"
              />
            </span>
          ))}
        </Reveal>
      </ScrollParallax>

      <div className="hero-inner" data-paused={paused || undefined}>
        {children}

        <aside className="hero-guide" aria-label="Thông tin nhanh">
          <ul className="visually-hidden">
            {tips.map((tip) => (
              <li key={tip}>{tip}</li>
            ))}
          </ul>
          <p key={active} className="speech-bubble" aria-hidden="true">
            {tips[active]}
          </p>
          <Mascot mood="happy" size={112} className="hero-mascot" />
        </aside>

        <div className="hero-controls">
          <div className="hero-dots">
            {SLIDES.map((file, index) => (
              <button
                key={file}
                type="button"
                className="hero-dot"
                aria-label={`Ảnh ${index + 1}`}
                aria-current={index === active || undefined}
                onClick={() => setActive(index)}
              >
                {index === active ? (
                  <span
                    className="hero-dot-fill"
                    onAnimationEnd={() =>
                      setActive((active + 1) % SLIDES.length)
                    }
                  />
                ) : null}
              </button>
            ))}
          </div>
          <button
            type="button"
            className="hero-pause"
            onClick={() => setPaused(!paused)}
          >
            {paused ? <PlayIcon size={16} /> : <PauseIcon size={16} />}
            {paused ? "Tiếp tục" : "Tạm dừng"}
          </button>
        </div>
      </div>
    </>
  );
}
