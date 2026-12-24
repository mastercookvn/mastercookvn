export const INGREDIENT_UNITS = ["kg", "lít", "quả", "bó", "hộp", "gói"];

/** Units are stored as short codes; screens and files spell them out. */
const UNIT_NAME: Record<string, string> = {
  g: "gam",
  kg: "kilôgam",
  mg: "miligam",
  ml: "mililít",
  l: "lít",
  piece: "cái",
};

export const unitName = (unit: string | undefined) =>
  UNIT_NAME[unit ?? ""] ?? unit ?? "";
