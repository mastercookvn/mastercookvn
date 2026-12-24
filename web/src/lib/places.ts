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

const COMMON_VN_AREAS = [
  "Quận 1, TP. Hồ Chí Minh",
  "Quận 3, TP. Hồ Chí Minh",
  "Quận 5, TP. Hồ Chí Minh",
  "Quận 7, TP. Hồ Chí Minh",
  "Quận 10, TP. Hồ Chí Minh",
  "Quận Bình Thạnh, TP. Hồ Chí Minh",
  "Quận Phú Nhuận, TP. Hồ Chí Minh",
  "Quận Tân Bình, TP. Hồ Chí Minh",
  "Quận Gò Vấp, TP. Hồ Chí Minh",
  "TP. Thủ Đức, TP. Hồ Chí Minh",
  "Quận Hoàn Kiếm, Hà Nội",
  "Quận Ba Đình, Hà Nội",
  "Quận Đống Đa, Hà Nội",
  "Quận Cầu Giấy, Hà Nội",
  "Quận Hai Bà Trưng, Hà Nội",
  "Quận Thanh Xuân, Hà Nội",
  "Quận Hải Châu, Đà Nẵng",
  "Quận Sơn Trà, Đà Nẵng",
  "TP. Biên Hòa, Đồng Nai",
  "TP. Thủ Dầu Một, Bình Dương",
  "TP. Cần Thơ",
];

const foldText = (text: string) =>
  text
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/Đ/g, "D")
    .toLowerCase();

/** Fallback local area suggestions when the external geocoder returns nothing or fails. */
export function fallbackPlaceSuggestions(query: string): string[] {
  const needle = foldText(query.trim());
  if (needle.length < PLACE_QUERY_MIN_LENGTH) return [];
  const matches = COMMON_VN_AREAS.filter((area) =>
    foldText(area).includes(needle)
  );
  return matches.slice(0, 6);
}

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
