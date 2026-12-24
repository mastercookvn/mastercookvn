import type { RecipeLine } from "@/lib/pricing";

export type DraftRecipeLine = {
  id: number;
  ingredient: string;
  quantity: string;
};

let lastLineId = 0;

export const draftRecipeLine = (
  ingredient = "",
  quantity = ""
): DraftRecipeLine => ({ id: ++lastLineId, ingredient, quantity });

export const parseQuantity = (text: string) =>
  Number(text.trim().replace(",", ".")) || 0;

export const isBlankLine = (line: DraftRecipeLine) =>
  !line.ingredient && !line.quantity.trim();

/** Finished lines only; half-filled ones are reported by `recipeLineError`. */
export const parseRecipe = (lines: DraftRecipeLine[]): RecipeLine[] =>
  lines
    .map((line) => ({
      ingredient: line.ingredient,
      quantity: parseQuantity(line.quantity),
    }))
    .filter((line) => line.ingredient && line.quantity > 0);

export type RecipeLineError = {
  field: "ingredient" | "quantity";
  text: string;
};

export function recipeLineError(line: DraftRecipeLine): RecipeLineError | null {
  if (isBlankLine(line)) return null;
  if (!line.ingredient) {
    return { field: "ingredient", text: "Chọn nguyên liệu trong danh sách" };
  }
  return parseQuantity(line.quantity) > 0
    ? null
    : { field: "quantity", text: "Nhập lượng lớn hơn 0" };
}
