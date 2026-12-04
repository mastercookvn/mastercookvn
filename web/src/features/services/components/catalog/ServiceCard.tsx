import { Reveal } from "@/components/motion/Reveal";
import { CardTitle } from "@/components/ui/CardTitle";
import { HighlightText } from "@/components/ui/HighlightText";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
import { formatMoney } from "@/lib/format";
import type { Service } from "@/models/catalog";

import { ServiceCardMedia } from "./ServiceCardMedia";

export function ServiceCard({
  service,
  query = "",
  index = 0,
}: {
  service: Service;
  /** Words to highlight from the services search. */
  query?: string;
  index?: number;
}) {
  return (
    <Reveal
      as="article"
      id={SITE_ANCHOR.service(service.id)}
      variant="up"
      delayMs={index * 80}
      className="service-card"
    >
      <ServiceCardMedia service={service} />
      <div className="service-card-body">
        <CardTitle>
          <HighlightText text={service.name} query={query} />
        </CardTitle>
        <p className="text-soft text-small flex-1">{service.description}</p>
        <span className="price">
          {formatMoney(service.price)} <small>/ {service.unit}</small>
        </span>
      </div>
    </Reveal>
  );
}
