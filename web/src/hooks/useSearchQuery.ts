"use client";

import { useState } from "react";

import { useQueryParam } from "./useQueryParam";

const REMEMBERED_WRITES = 20;

/**
 * Search text kept in `?q=` so a search can be shared, while the field types
 * from local state: an input driven by the URL lags and breaks Telex/VNI input.
 */
export function useSearchQuery() {
  const [param, setParam] = useQueryParam("q", { replace: true });
  const urlText = param ?? "";
  const [text, setText] = useState(urlText);
  const [syncedText, setSyncedText] = useState(urlText);
  // The URL catches up with typing late, one keystroke at a time.
  const [written, setWritten] = useState<string[]>([]);

  // A link elsewhere, such as the site search, changed the URL: show what it says.
  if (urlText !== syncedText) {
    setSyncedText(urlText);
    const acknowledged = written.lastIndexOf(urlText);
    if (acknowledged === -1) {
      setText(urlText);
      setWritten([]);
    } else {
      setWritten(written.slice(acknowledged + 1));
    }
  }

  const setQuery = (next: string) => {
    const nextUrlText = next.trim() ? next : "";
    setText(next);
    setWritten((values) => [...values, nextUrlText].slice(-REMEMBERED_WRITES));
    setParam(nextUrlText || null);
  };

  return [text, setQuery] as const;
}
