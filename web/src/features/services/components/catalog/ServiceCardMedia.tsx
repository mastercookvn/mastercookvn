import { FlowerIcon } from "@/components/icons";

/** Services have no photo in the API, so every card shows the service icon. */
export function ServiceCardMedia() {
  return (
    <div className="service-card-media">
      <FlowerIcon size={44} />
    </div>
  );
}
