export type PhotonFeature = {
  properties: Partial<
    Record<
      | "name"
      | "housenumber"
      | "street"
      | "locality"
      | "district"
      | "county"
      | "city"
      | "state",
      string
    >
  >;
};

export const PLACE_QUERY_MIN_LENGTH = 3;

/** One-line Vietnamese address from the most to the least specific part, without repeats. */
export function placeLabel({ properties }: PhotonFeature): string {
  const { name, housenumber, street } = properties;
  const parts = [
    name,
    [housenumber, street].filter(Boolean).join(" "),
    properties.locality,
    properties.district,
    properties.county,
    properties.city,
    properties.state,
  ].filter((part): part is string => Boolean(part));
  return [...new Set(parts)].join(", ");
}
