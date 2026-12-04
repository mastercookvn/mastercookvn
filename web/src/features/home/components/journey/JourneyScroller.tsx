"use client";

import { MediaImage } from "@/components/ui/MediaImage";
import { useEffect, useRef, useState } from "react";

import { JourneyStep } from "./JourneyStep";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

import { journeyImage, journeyStepsFor } from "./journeySteps";

/** M07 */
export function JourneyScroller() {
  const journeySteps = journeyStepsFor(useBusinessSettings());
  const [active, setActive] = useState(0);
  const steps = useRef<(HTMLDivElement | null)[]>([]);

  useEffect(() => {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            setActive(Number((entry.target as HTMLElement).dataset.step));
          }
        });
      },
      { rootMargin: "-45% 0px -45% 0px" }
    );
    steps.current.forEach((step) => step && observer.observe(step));
    return () => observer.disconnect();
  }, []);

  return (
    <div className="journey-grid">
      <div className="journey-stage">
        {journeySteps.map((step, index) => (
          <span
            key={step.title}
            className={index === active ? "media is-active" : "media"}
          >
            <MediaImage
              imageKey={journeyImage(index)}
              alt={`Minh họa: ${step.title}`}
              sizes="(max-width: 1320px) 55vw, 700px"
            />
          </span>
        ))}
      </div>
      <div className="journey-steps">
        <span
          className="journey-progress"
          style={{ height: `${((active + 1) / journeySteps.length) * 100}%` }}
        />
        {journeySteps.map((step, index) => (
          <JourneyStep
            key={step.title}
            step={step}
            index={index}
            active={index === active}
            stepRef={(element) => {
              steps.current[index] = element;
            }}
          />
        ))}
      </div>
    </div>
  );
}
