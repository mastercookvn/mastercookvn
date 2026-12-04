import { highlightParts } from "@/lib/search";

/** `text` with the words of `query` marked, ignoring tone marks. */
export function HighlightText({
  text,
  query,
}: {
  text: string;
  query: string;
}) {
  if (!query.trim()) return text;
  return highlightParts(text, query).map((part, index) =>
    part.match ? (
      <mark key={index} className="search-mark">
        {part.text}
      </mark>
    ) : (
      part.text
    )
  );
}
