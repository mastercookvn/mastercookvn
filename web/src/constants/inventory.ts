/** Suggestions only: a unit is free text. */
export const INGREDIENT_UNITS = [
  "kg",
  "g",
  "l",
  "ml",
  "piece",
  "quả",
  "bó",
  "hộp",
  "gói",
];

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

const foldUnit = (text: string) =>
  text.trim().normalize("NFC").toLocaleLowerCase("vi");

/** The code to store for a typed unit; spellings already in use win. */
export function unitCode(text: string, inUse: readonly string[]) {
  const typed = foldUnit(text);
  return (
    [...inUse, ...INGREDIENT_UNITS, ...Object.keys(UNIT_NAME)].find(
      (code) => foldUnit(code) === typed || foldUnit(unitName(code)) === typed
    ) ?? text.trim().normalize("NFC")
  );
}
