/**
 * Lowercase text without Vietnamese tone marks, so "ga nuong" finds "Gà nướng".
 * Each character folds to exactly one, so offsets match the original text.
 */
export const foldText = (text: string) =>
  Array.from(text.toLowerCase(), (char) =>
    char === "đ" ? "d" : (char.normalize("NFD").replace(/[̀-ͯ]/g, "")[0] ?? char)
  ).join("");

const searchWords = (query: string) =>
  foldText(query).split(/\s+/).filter(Boolean);

/** Every word of the query appears somewhere in the fields, in any order. */
export function matchesSearch(
  query: string,
  fields: readonly (string | undefined)[]
): boolean {
  const haystack = foldText(fields.filter(Boolean).join(" "));
  return searchWords(query).every((word) => haystack.includes(word));
}

export type TextPart = { text: string; match: boolean };

/** Splits `text` into runs that do and do not match the query words, for highlighting. */
export function highlightParts(text: string, query: string): TextPart[] {
  const folded = foldText(text);
  const marked = new Array<boolean>(text.length).fill(false);
  for (const word of searchWords(query)) {
    for (
      let at = folded.indexOf(word);
      at !== -1;
      at = folded.indexOf(word, at + word.length)
    ) {
      marked.fill(true, at, at + word.length);
    }
  }
  const parts: TextPart[] = [];
  marked.forEach((match, index) => {
    const last = parts.at(-1);
    if (last && last.match === match) last.text += text[index];
    else parts.push({ text: text[index], match });
  });
  return parts;
}
